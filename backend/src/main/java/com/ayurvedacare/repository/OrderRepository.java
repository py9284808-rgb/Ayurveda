package com.ayurvedacare.repository;

import com.ayurvedacare.model.Order;
import com.ayurvedacare.model.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {
    Optional<Order> findByOrderNumber(String orderNumber);
    Optional<Order> findByOrderNumberAndBusinessId(String orderNumber, Long businessId);
    Optional<Order> findByOrderNumberAndCustomerId(String orderNumber, Long customerId);

    List<Order> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    List<Order> findByBusinessIdOrderByCreatedAtDesc(Long businessId);
    List<Order> findByBusinessIdAndOrderStatusOrderByCreatedAtDesc(Long businessId, OrderStatus status);

    @Query("""
        SELECT o FROM Order o
        WHERE o.businessId = :businessId
          AND (:status IS NULL OR o.orderStatus = :status)
          AND (:keyword IS NULL OR (
                LOWER(o.orderNumber) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
                LOWER(o.shippingName) LIKE LOWER(CONCAT('%', :keyword, '%'))
              ))
        ORDER BY o.createdAt DESC
    """)
    List<Order> searchMerchantOrders(
        @Param("businessId") Long businessId,
        @Param("status") OrderStatus status,
        @Param("keyword") String keyword
    );

    long countByBusinessId(Long businessId);
    long countByBusinessIdAndOrderStatus(Long businessId, OrderStatus status);

    @Query("SELECT COUNT(DISTINCT o.customerId) FROM Order o WHERE o.businessId = :businessId")
    long countDistinctCustomersByBusinessId(@Param("businessId") Long businessId);

    long countByCreatedAtAfter(LocalDateTime date);
}
