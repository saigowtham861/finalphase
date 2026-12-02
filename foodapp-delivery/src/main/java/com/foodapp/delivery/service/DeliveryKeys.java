package com.foodapp.delivery.service;

import org.springframework.data.geo.Point;
import org.springframework.data.redis.core.StringRedisTemplate;

/** Redis keys + small helpers shared by partner / dispatch / delivery services. */
public final class DeliveryKeys {
    public static final String GEO = "partners:geo";
    private DeliveryKeys() {}

    public static String loc(Long partnerId) { return "partner:loc:" + partnerId; }       // "lat,lng", 90s TTL (heartbeat)
    public static String offer(Long partnerId) { return "partner:offer:" + partnerId; }   // orderId, offer TTL
    public static String active(Long partnerId) { return "partner:active:" + partnerId; } // orderId of current delivery
    public static String dbSync(Long partnerId) { return "partner:dbsync:" + partnerId; }

    /** Returns {lat, lng} or null if the partner has no fresh location. */
    public static double[] readLocation(StringRedisTemplate redis, Long partnerId) {
        String v = redis.opsForValue().get(loc(partnerId));
        if (v == null) return null;
        String[] parts = v.split(",");
        if (parts.length != 2) return null;
        try {
            return new double[]{Double.parseDouble(parts[0]), Double.parseDouble(parts[1])};
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Puts the partner back in the searchable geo index using their last heartbeat location. */
    public static void restoreGeo(StringRedisTemplate redis, Long partnerId) {
        double[] l = readLocation(redis, partnerId);
        if (l != null) redis.opsForGeo().add(GEO, new Point(l[1], l[0]), String.valueOf(partnerId));
    }
}
