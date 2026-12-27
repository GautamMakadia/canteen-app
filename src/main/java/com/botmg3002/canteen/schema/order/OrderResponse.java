package com.botmg3002.canteen.schema.order;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.botmg3002.canteen.model.Order;
import com.botmg3002.canteen.schema.canteen.CanteenResponse;
import com.botmg3002.canteen.schema.customer.CustomerResponse;

public record OrderResponse(
        Long id,
        UUID publicId,
        Long customerId,
        Long canteenId,
        BigDecimal total,
        int itemCount,
        String status,
        String canceledReason,
        Instant createdAt,
        Instant updatedAt,
        List<OrderItemResponse> orderItems,
        CustomerResponse customer,
        CanteenResponse canteen
) {
    public static OrderResponse from(Order order) {
        if (order == null) {
            return null;
        }
        List<OrderItemResponse> items = order.getOrderItems() == null
                ? List.of()
                : order.getOrderItems().stream()
                        .map(OrderItemResponse::from)
                        .toList();
        return new OrderResponse(
                order.getId(),
                order.getPublicId(),
                order.getCustomer() != null ? order.getCustomer().getId() : null,
                order.getCanteen() != null ? order.getCanteen().getId() : null,
                order.getTotal() == null ? BigDecimal.ZERO.setScale(2) : order.getTotal(),
                order.getItemCount() == null ? 0 : order.getItemCount(),
                order.getStatus() != null ? order.getStatus().name() : null,
                order.getCanceledReason(),
                order.getCreatedAt(),
                order.getUpdatedAt(),
                items,
                CustomerResponse.from(order.getCustomer()),
                CanteenResponse.from(order.getCanteen()));
    }
}
