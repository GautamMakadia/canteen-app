package com.botmg3002.canteen.schema.item;

import java.math.BigDecimal;

import com.botmg3002.canteen.model.SubItemType;

public record SubItemTypeResponse(Long id, String name, BigDecimal extraPrice, Long itemId) {

    public static SubItemTypeResponse from(SubItemType subItemType) {
        if (subItemType == null) {
            return null;
        }
        return new SubItemTypeResponse(
                subItemType.getId(),
                subItemType.getName(),
                subItemType.getExtraPrice(),
                subItemType.getItem() != null ? subItemType.getItem().getId() : null);
    }
}
