package com.botmg3002.canteen.schema.cart;

import com.botmg3002.canteen.model.CartItem;
import com.botmg3002.canteen.schema.item.ItemResponse;
import com.botmg3002.canteen.schema.item.SubItemTypeResponse;

public record CartItemResponse(
        Long id,
        ItemResponse item,
        SubItemTypeResponse subItemType,
        int quantity
) {
    public static CartItemResponse from(CartItem cartItem) {
        if (cartItem == null) {
            return null;
        }
        return new CartItemResponse(
                cartItem.getId(),
                ItemResponse.from(cartItem.getItem()),
                SubItemTypeResponse.from(cartItem.getSubItemType()),
                cartItem.getQuantity() == null ? 0 : cartItem.getQuantity());
    }
}
