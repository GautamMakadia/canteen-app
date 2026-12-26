package com.botmg3002.canteen.schema.item;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import com.botmg3002.canteen.model.Canteen;
import com.botmg3002.canteen.model.Category;
import com.botmg3002.canteen.model.Item;
import com.botmg3002.canteen.model.SubItemType;

public record ItemRequest(
        @NotBlank(message = "Item name is required")
        String name,

        String imageUrl,

        @NotNull(message = "Price is required")
        @Positive(message = "Price must be positive")
        @Digits(integer = 8, fraction = 2, message = "Price must have at most 8 integer digits and 2 decimal places")
        BigDecimal price,

        @NotNull(message = "canteenId is required")
        Long canteenId,

        @NotNull(message = "categoryId is required")
        Long categoryId,

        @Valid
        Set<SubItemTypeRequest> subItemTypes,

        Boolean isAvailable
) {
    public Item toEntity() {
        Item item = new Item();
        item.setName(name);
        item.setImageUrl(imageUrl);
        item.setPrice(price);
        item.setIsAvailable(Boolean.TRUE.equals(isAvailable));

        Canteen canteen = new Canteen();
        canteen.setId(canteenId);
        item.setCanteen(canteen);

        Category category = new Category();
        category.setId(categoryId);
        item.setCategory(category);

        Set<SubItemType> subs = subItemTypes == null
                ? new HashSet<>()
                : subItemTypes.stream()
                        .map(SubItemTypeRequest::toEntity)
                        .collect(Collectors.toSet());
        item.setSubItemTypes(subs);
        return item;
    }
}
