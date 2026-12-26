package com.botmg3002.canteen.schema.order;

import java.util.Set;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import com.botmg3002.canteen.model.OrderStatus;

public record OrderRequest(
        @NotNull(message = "canteenId is required")
        Long canteenId,

        // Ignored server-side; derived from authenticated principal.
        Long customerId,

        // Ignored server-side; computed from selected cart items.
        int itemCount,

        // Ignored server-side; new orders always start as CREATED.
        OrderStatus status,

        @NotEmpty(message = "cartItemIds must not be empty")
        Set<Long> cartItemIds
) {
}
