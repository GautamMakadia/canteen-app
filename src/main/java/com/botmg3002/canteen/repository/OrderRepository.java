package com.botmg3002.canteen.repository;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.botmg3002.canteen.model.Order;
import com.botmg3002.canteen.model.OrderStatus;

public interface OrderRepository extends JpaRepository<Order, Long> {

    Optional<Order> findByPublicId(UUID publicId);

    default List<Order> findAllByToday(ZoneId zone) {
        LocalDate today = LocalDate.now(zone);
        return findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                today.atStartOfDay(zone).toInstant(), today.plusDays(1).atStartOfDay(zone).toInstant());
    }

    default List<Order> findTodayOrdersByCanteenId(Long canteenId, ZoneId zone) {
        LocalDate today = LocalDate.now(zone);
        return findByCanteenIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                canteenId, today.atStartOfDay(zone).toInstant(), today.plusDays(1).atStartOfDay(zone).toInstant());
    }

    default List<Order> findTodayOrdersByCustomerId(Long customerId, ZoneId zone) {
        LocalDate today = LocalDate.now(zone);
        return findByCustomerIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                customerId, today.atStartOfDay(zone).toInstant(), today.plusDays(1).atStartOfDay(zone).toInstant());
    }

    default List<Order> findTodayByOrderStatus(Long canteenId, OrderStatus status, ZoneId zone) {
        LocalDate today = LocalDate.now(zone);
        return findByCanteenIdAndStatusAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                canteenId, status, today.atStartOfDay(zone).toInstant(), today.plusDays(1).atStartOfDay(zone).toInstant());
    }

    @Query("SELECT o FROM Order o WHERE o.createdAt >= :since AND o.customer.id = :customerId")
    List<Order> findHistoryByCustomer(@Param("since") Instant since,
            @Param("customerId") Long customerId);

    List<Order> findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(Instant start, Instant end);

    List<Order> findByCanteenIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
            Long canteenId, Instant start, Instant end);

    List<Order> findByCanteenIdAndStatusAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
            Long canteenId, OrderStatus status, Instant start, Instant end);

    List<Order> findByCustomerIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
            Long customerId, Instant start, Instant end);

    Optional<Order> findByCustomerIdAndIdempotencyKey(Long customerId, String idempotencyKey);
}
