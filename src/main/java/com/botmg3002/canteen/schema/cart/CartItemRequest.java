package com.botmg3002.canteen.schema.cart;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CartItemRequest(
        @NotNull(message = "itemId is required")
        Long itemId,

        Long subItemTypeId,

        @Positive(message = "quantity must be positive")
        Integer quantity
) {
}
