package com.botmg3002.canteen.repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.botmg3002.canteen.model.Order;
import com.botmg3002.canteen.model.OrderStatus;

public interface OrderRepository extends JpaRepository<Order, Long> {

    default List<Order> findAllByToday(ZoneId zone) {
        LocalDate today = LocalDate.now(zone);
        return findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                today.atStartOfDay(), today.plusDays(1).atStartOfDay());
    }

    default List<Order> findTodayOrdersByCanteenId(Long canteenId, ZoneId zone) {
        LocalDate today = LocalDate.now(zone);
        return findByCanteenIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                canteenId, today.atStartOfDay(), today.plusDays(1).atStartOfDay());
    }

    default List<Order> findTodayOrdersByCustomerId(Long customerId, ZoneId zone) {
        LocalDate today = LocalDate.now(zone);
        return findByCustomerIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                customerId, today.atStartOfDay(), today.plusDays(1).atStartOfDay());
    }

    default List<Order> findTodayByOrderStatus(Long canteenId, OrderStatus status, ZoneId zone) {
        LocalDate today = LocalDate.now(zone);
        return findByCanteenIdAndStatusAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                canteenId, status, today.atStartOfDay(), today.plusDays(1).atStartOfDay());
    }

    @Query("SELECT o FROM Order o WHERE o.createdAt >= :since AND o.customer.id = :customerId")
    List<Order> findHistoryByCustomer(@Param("since") LocalDateTime since,
            @Param("customerId") Long customerId);

    List<Order> findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(LocalDateTime start, LocalDateTime end);

    List<Order> findByCanteenIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
            Long canteenId, LocalDateTime start, LocalDateTime end);

    List<Order> findByCanteenIdAndStatusAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
            Long canteenId, OrderStatus status, LocalDateTime start, LocalDateTime end);

    List<Order> findByCustomerIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
            Long customerId, LocalDateTime start, LocalDateTime end);

    Optional<Order> findByCustomerIdAndIdempotencyKey(Long customerId, String idempotencyKey);
}
