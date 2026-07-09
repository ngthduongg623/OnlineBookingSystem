package com.obs.booking.repository;

import com.obs.booking.entity.OrderItem;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {
    @Query("select i from OrderItem i join fetch i.seat where i.ticketOrder.id = :orderId")
    List<OrderItem> findWithSeatsByOrderId(@Param("orderId") Long orderId);
}
