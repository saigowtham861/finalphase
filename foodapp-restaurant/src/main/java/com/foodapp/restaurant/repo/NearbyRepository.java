package com.foodapp.restaurant.repo;

import com.foodapp.restaurant.dto.RestaurantDtos.NearbyRestaurant;
import com.foodapp.restaurant.util.OpenHours;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalTime;
import java.util.List;

/**
 * Geo search with MySQL: bounding-box prefilter (uses idx_rest_status_geo) + exact ST_Distance_Sphere.
 */
@Repository
public class NearbyRepository {
    private final NamedParameterJdbcTemplate jdbc;

    public NearbyRepository(NamedParameterJdbcTemplate jdbc) { this.jdbc = jdbc; }

    public List<NearbyRestaurant> search(double lat, double lng, double radiusKm, String cuisine, String q,
                                         boolean sortByRating, int limit, int offset) {
        double dLat = radiusKm / 111.0;
        double dLng = radiusKm / (111.0 * Math.max(0.01, Math.cos(Math.toRadians(lat))));

        MapSqlParameterSource p = new MapSqlParameterSource()
                .addValue("lat", lat).addValue("lng", lng).addValue("radius", radiusKm)
                .addValue("minLat", lat - dLat).addValue("maxLat", lat + dLat)
                .addValue("minLng", lng - dLng).addValue("maxLng", lng + dLng)
                .addValue("limit", limit).addValue("offset", offset);

        StringBuilder filters = new StringBuilder();
        if (cuisine != null && !cuisine.isBlank()) {
            filters.append(" AND r.cuisine LIKE :cuisine");
            p.addValue("cuisine", "%" + cuisine.trim() + "%");
        }
        if (q != null && !q.isBlank()) {
            filters.append(" AND (r.name LIKE :q OR r.cuisine LIKE :q OR EXISTS (")
                   .append("SELECT 1 FROM menu_items m WHERE m.restaurant_id = r.id AND m.available = 1 AND m.name LIKE :q))");
            p.addValue("q", "%" + q.trim() + "%");
        }

        String order = sortByRating ? "t.avg_rating DESC, t.distance_km ASC" : "t.distance_km ASC";
        String sql = """
            SELECT * FROM (
              SELECT r.id, r.name, r.cuisine, r.city, r.lat, r.lng, r.avg_rating, r.rating_count,
                     r.open_time, r.close_time, r.min_order_amount, r.avg_prep_minutes,
                     ST_Distance_Sphere(POINT(r.lng, r.lat), POINT(:lng, :lat)) / 1000 AS distance_km
              FROM restaurants r
              WHERE r.status = 'ACTIVE'
                AND r.lat BETWEEN :minLat AND :maxLat
                AND r.lng BETWEEN :minLng AND :maxLng
            """ + filters + """
            ) t
            WHERE t.distance_km <= :radius
            ORDER BY """ + " " + order + " LIMIT :limit OFFSET :offset";

        return jdbc.query(sql, p, (rs, i) -> new NearbyRestaurant(
                rs.getLong("id"), rs.getString("name"), rs.getString("cuisine"), rs.getString("city"),
                rs.getDouble("lat"), rs.getDouble("lng"),
                Math.round(rs.getDouble("distance_km") * 100.0) / 100.0,
                rs.getDouble("avg_rating"), rs.getInt("rating_count"),
                OpenHours.isOpenNow(LocalTime.parse(rs.getString("open_time")), LocalTime.parse(rs.getString("close_time"))),
                rs.getBigDecimal("min_order_amount"), rs.getInt("avg_prep_minutes")));
    }
}
