package com.foodapp.delivery.repo;

import com.foodapp.delivery.entity.Delivery;
import com.foodapp.delivery.entity.DeliveryStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface DeliveryRepository extends JpaRepository<Delivery, Long> {
    Optional<Delivery> findByOrderId(Long orderId);
    List<Delivery> findByStatus(DeliveryStatus status);
    Optional<Delivery> findFirstByPartnerIdAndStatusInOrderByIdDesc(Long partnerId, Collection<DeliveryStatus> statuses);
    Page<Delivery> findAllByOrderByIdDesc(Pageable pageable);
    Page<Delivery> findByStatusOrderByIdDesc(DeliveryStatus status, Pageable pageable);
    long countByPartnerIdAndStatusAndDeliveredAtGreaterThanEqual(Long partnerId, DeliveryStatus status, LocalDateTime since);

    @Query("select sum(d.deliveryFee) from Delivery d where d.partnerId = :pid and d.status = :status and d.deliveredAt >= :since")
    BigDecimal sumPayout(@Param("pid") Long partnerId, @Param("status") DeliveryStatus status, @Param("since") LocalDateTime since);
}
