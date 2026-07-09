package com.obs.booking.repository;

import com.obs.booking.entity.OrderStatus;
import com.obs.booking.entity.PaymentMethod;
import com.obs.booking.entity.TicketOrder;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TicketOrderRepository extends JpaRepository<TicketOrder, Long> {
    @Query("""
            select distinct o from TicketOrder o
            join fetch o.showtime s
            join fetch s.program
            left join fetch o.deliveryStaff
            where o.customer.username = :username
            order by o.createdAt desc
            """)
    List<TicketOrder> findCustomerOrders(@Param("username") String username);

    @Query("""
            select distinct o from TicketOrder o
            join fetch o.customer
            join fetch o.showtime s
            join fetch s.program
            left join fetch o.deliveryStaff
            where o.paymentMethod = :method
            order by o.createdAt desc
            """)
    List<TicketOrder> findCashOrders(@Param("method") PaymentMethod method);

    @Query("""
            select distinct o from TicketOrder o
            join fetch o.customer
            join fetch o.showtime s
            join fetch s.program
            where o.deliveryStaff.username = :username and o.status in :statuses
            order by o.createdAt desc
            """)
    List<TicketOrder> findAssignedOrders(@Param("username") String username, @Param("statuses") List<OrderStatus> statuses);

    @Query("""
            select coalesce(sum(o.totalAmount), 0)
            from TicketOrder o
            where o.status in :statuses and o.createdAt between :from and :to
            """)
    java.math.BigDecimal sumRevenue(@Param("statuses") List<OrderStatus> statuses,
                                    @Param("from") LocalDateTime from,
                                    @Param("to") LocalDateTime to);

    @Query("""
            select coalesce(sum(o.totalAmount), 0)
            from TicketOrder o
            where o.showtime.id = :showtimeId
              and o.status in :statuses
              and o.createdAt between :from and :to
            """)
    java.math.BigDecimal sumRevenueByShowtime(@Param("showtimeId") Long showtimeId,
                                              @Param("statuses") List<OrderStatus> statuses,
                                              @Param("from") LocalDateTime from,
                                              @Param("to") LocalDateTime to);

    long countByCreatedAtBetween(LocalDateTime from, LocalDateTime to);

    long countByStatusInAndCreatedAtBetween(List<OrderStatus> statuses, LocalDateTime from, LocalDateTime to);
}
