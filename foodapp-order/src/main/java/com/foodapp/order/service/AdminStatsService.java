package com.foodapp.order.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class AdminStatsService {
    private final JdbcTemplate jdbc;

    public AdminStatsService(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public Map<String, Object> stats() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("ordersByStatus", grouped("SELECT status AS k, COUNT(*) AS c FROM orders GROUP BY status"));
        out.put("ordersToday", jdbc.queryForObject("SELECT COUNT(*) FROM orders WHERE created_at >= CURDATE()", Long.class));
        out.put("deliveredRevenue", jdbc.queryForObject(
                "SELECT COALESCE(SUM(total), 0) FROM orders WHERE status = 'DELIVERED'", BigDecimal.class));
        out.put("usersByRole", grouped("SELECT role AS k, COUNT(*) AS c FROM users GROUP BY role"));
        out.put("restaurantsByStatus", grouped("SELECT status AS k, COUNT(*) AS c FROM restaurants GROUP BY status"));
        out.put("partnersByStatus", grouped("SELECT status AS k, COUNT(*) AS c FROM delivery_partners GROUP BY status"));
        return out;
    }

    private Map<String, Long> grouped(String sql) {
        Map<String, Long> m = new LinkedHashMap<>();
        jdbc.query(sql, rs -> {
            m.put(rs.getString("k"), rs.getLong("c"));
        });
        return m;
    }
}
