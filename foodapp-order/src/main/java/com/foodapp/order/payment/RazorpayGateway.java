package com.foodapp.order.payment;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.foodapp.common.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

/** Razorpay REST integration (no SDK). Enable with app.payment.provider=razorpay + keys. */
@Component
@ConditionalOnProperty(name = "app.payment.provider", havingValue = "razorpay")
public class RazorpayGateway implements PaymentGateway {
    private static final String BASE = "https://api.razorpay.com/v1";

    private final HttpClient http = HttpClient.newHttpClient();
    private final ObjectMapper mapper;
    private final String keyId;
    private final String keySecret;

    public RazorpayGateway(ObjectMapper mapper,
                           @Value("${app.payment.razorpay.key-id}") String keyId,
                           @Value("${app.payment.razorpay.key-secret}") String keySecret) {
        this.mapper = mapper;
        this.keyId = keyId;
        this.keySecret = keySecret;
    }

    @Override public String name() { return "razorpay"; }
    @Override public String publicKey() { return keyId; }

    @Override
    public GatewayOrder createOrder(Long orderId, BigDecimal amount) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("amount", toPaise(amount));
        body.put("currency", "INR");
        body.put("receipt", "order_" + orderId);
        String res = post(BASE + "/orders", body);
        try {
            return new GatewayOrder(mapper.readTree(res).path("id").asText());
        } catch (IOException e) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Invalid response from payment gateway");
        }
    }

    @Override
    public void refund(String providerPaymentId, BigDecimal amount) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("amount", toPaise(amount));
        post(BASE + "/payments/" + providerPaymentId + "/refund", body);
    }

    private String post(String url, Map<String, Object> body) {
        try {
            String auth = Base64.getEncoder().encodeToString((keyId + ":" + keySecret).getBytes(StandardCharsets.UTF_8));
            HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Basic " + auth)
                    .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)))
                    .build();
            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() >= 300) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "Payment gateway error: HTTP " + res.statusCode());
            }
            return res.body();
        } catch (IOException e) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Payment gateway unavailable");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Payment gateway interrupted");
        }
    }

    private long toPaise(BigDecimal amount) {
        return amount.movePointRight(2).longValueExact();
    }
}
