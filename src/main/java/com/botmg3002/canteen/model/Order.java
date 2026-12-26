package com.botmg3002.canteen.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(
    name = "`orders`",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_orders_customer_idempotency",
        columnNames = {"customer_id", "idempotency_key"}
    )
)
public class Order {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Integer itemCount;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal total;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<OrderItem> orderItems = new HashSet<>();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "canteenId")
    private Canteen canteen;

    @Enumerated(EnumType.STRING)
    private OrderStatus status;

    @Column(length = 255)
    private String canceledReason;

    private Long statusChangedByUserId;

    @Column(name = "idempotency_key", length = 100)
    private String idempotencyKey;

    @CreationTimestamp
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;

    @Version
    private Long version = 0L;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customerId")
    private Customer customer;

    public OrderItem addOrderItem(Item item, SubItemType subItemType, int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }
        BigDecimal unitPrice = item.getPrice();
        BigDecimal extraPrice = subItemType == null ? BigDecimal.ZERO : subItemType.getExtraPrice();
        BigDecimal lineTotal = unitPrice.add(extraPrice).multiply(BigDecimal.valueOf(quantity));

        OrderItem orderItem = new OrderItem();
        orderItem.setOrder(this);
        orderItem.setItem(item);
        orderItem.setItemName(item.getName());
        orderItem.setUnitPrice(unitPrice);
        orderItem.setSubItemType(subItemType);
        orderItem.setSubItemName(subItemType == null ? null : subItemType.getName());
        orderItem.setSubItemExtraPrice(extraPrice);
        orderItem.setQuantity(quantity);
        orderItem.setLineTotal(lineTotal);

        orderItems.add(orderItem);
        return orderItem;
    }
}
