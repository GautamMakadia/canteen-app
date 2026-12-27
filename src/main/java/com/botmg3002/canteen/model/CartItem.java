package com.botmg3002.canteen.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Check;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "cart_item")
@Check(constraints = "quantity > 0")
public class CartItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @ManyToOne
    @JoinColumn(name = "item_id", nullable = false)
    private Item item;

    @ManyToOne(optional = true)
    @JoinColumn(name = "sub_item_type_id", nullable = true)
    private SubItemType subItemType;

    @Column(nullable = false)
    private Integer quantity;

    @Version
    @Column(nullable = false)
    private Long version = 0L;

    public CartItem(Long id, Customer customer, Item item, SubItemType subItemType, Integer quantity) {
        this.id = id;
        this.customer = customer;
        this.item = item;
        this.subItemType = subItemType;
        this.quantity = quantity;
        this.version = 0L;
    }

    public void incrementQuantity() {
        incrementQuantity(1);
    }

    public void incrementQuantity(int delta) {
        if (delta <= 0) {
            throw new IllegalArgumentException("Quantity increment must be positive");
        }
        this.quantity = (this.quantity == null ? 0 : this.quantity) + delta;
    }

    public void decrementQuantity() {
        if (this.quantity == null || this.quantity <= 1) {
            return;
        }
        this.quantity--;
    }
}
