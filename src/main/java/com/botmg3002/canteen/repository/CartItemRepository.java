package com.botmg3002.canteen.repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.botmg3002.canteen.model.CartItem;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {

    @EntityGraph(attributePaths = {"item", "item.subItemTypes", "subItemType"})
    Set<CartItem> findByCustomerId(Long customerId);

    @EntityGraph(attributePaths = {"item", "item.subItemTypes", "subItemType"})
    List<CartItem> findByCustomerIdAndItemCanteenId(Long customerId, Long canteenId);

    @EntityGraph(attributePaths = {"item", "item.subItemTypes", "subItemType"})
    @Query("""
            SELECT c
            FROM CartItem c
            WHERE c.customer.id = :customerId
              AND c.item.id = :itemId
              AND (c.subItemType.id = :subItemId OR (:subItemId IS NULL AND c.subItemType IS NULL))
            """)
    Optional<CartItem> findCartItem(
            @Param("customerId") Long customerId,
            @Param("itemId") Long itemId,
            @Param("subItemId") Long subItemId);

    Optional<CartItem> findByIdAndCustomerId(Long id, Long customerId);

    Set<CartItem> findByCustomerIdAndIdIn(Long customerId, Set<Long> cartItemIds);

    boolean existsByCustomerIdAndItemCanteenIdNot(Long customerId, Long canteenId);

}
