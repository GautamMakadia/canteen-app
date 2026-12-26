package com.botmg3002.canteen.schema.item;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import com.botmg3002.canteen.model.SubItemType;

public record SubItemTypeRequest(
        @NotBlank(message = "Sub-item name is required")
        String name,

        @NotNull(message = "extraPrice is required")
        @PositiveOrZero(message = "extraPrice must be zero or positive")
        @Digits(integer = 8, fraction = 2, message = "extraPrice must have at most 8 integer digits and 2 decimal places")
        BigDecimal extraPrice
) {
    public SubItemType toEntity() {
        SubItemType subItemType = new SubItemType();
        subItemType.setName(name);
        subItemType.setExtraPrice(extraPrice);
        return subItemType;
    }
}
