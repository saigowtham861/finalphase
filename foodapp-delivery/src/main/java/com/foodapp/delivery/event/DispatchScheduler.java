package com.foodapp.delivery.event;

import com.foodapp.delivery.entity.Delivery;
import com.foodapp.delivery.entity.DeliveryStatus;
import com.foodapp.delivery.repo.DeliveryRepository;
import com.foodapp.delivery.service.DispatchService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Every 10s: re-offer deliveries whose offer timed out / was declined / found nobody earlier. */
@Component
public class DispatchScheduler {
    private static final Logger log = LoggerFactory.getLogger(DispatchScheduler.class);

    private final DeliveryRepository deliveries;
    private final DispatchService dispatch;

    public DispatchScheduler(DeliveryRepository deliveries, DispatchService dispatch) {
        this.deliveries = deliveries;
        this.dispatch = dispatch;
    }

    @Scheduled(fixedDelay = 10_000, initialDelay = 15_000)
    public void tick() {
        for (Delivery d : deliveries.findByStatus(DeliveryStatus.SEARCHING)) {
            try {
                if (dispatch.isDue(d)) dispatch.offerToNext(d.getId());
            } catch (Exception e) {
                log.warn("Dispatch retry failed for delivery {}: {}", d.getId(), e.getMessage());
            }
        }
    }
}
