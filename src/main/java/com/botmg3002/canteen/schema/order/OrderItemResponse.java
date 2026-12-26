package com.botmg3002.canteen.schema.order;

import java.math.BigDecimal;

import com.botmg3002.canteen.model.OrderItem;
import com.botmg3002.canteen.schema.item.SubItemTypeResponse;

public record OrderItemResponse(
        Long id,
        Long itemId,
        Long orderId,
        String name,
        BigDecimal price,
        String subItemName,
        BigDecimal subItemExtraPrice,
        BigDecimal lineTotal,
        SubItemTypeResponse subItemType,
        int quantity
) {
    public static OrderItemResponse from(OrderItem orderItem) {
        if (orderItem == null) {
            return null;
        }
        return new OrderItemResponse(
                orderItem.getId(),
                orderItem.getItem() != null ? orderItem.getItem().getId() : null,
                orderItem.getOrder() != null ? orderItem.getOrder().getId() : null,
                orderItem.getItemName(),
                orderItem.getUnitPrice(),
                orderItem.getSubItemName(),
                orderItem.getSubItemExtraPrice(),
                orderItem.getLineTotal(),
                SubItemTypeResponse.from(orderItem.getSubItemType()),
                orderItem.getQuantity() == null ? 0 : orderItem.getQuantity());
    }
}
