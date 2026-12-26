package com.botmg3002.canteen.schema.item;

import java.math.BigDecimal;
import java.util.Set;
import java.util.stream.Collectors;

import com.botmg3002.canteen.model.Item;

public record ItemResponse(
        Long id,
        String name,
        String imageUrl,
        BigDecimal price,
        Long canteenId,
        Long categoryId,
        Set<SubItemTypeResponse> subItemTypes,
        Boolean isAvailable
) {
    public static ItemResponse from(Item item) {
        if (item == null) {
            return null;
        }
        Set<SubItemTypeResponse> subs = item.getSubItemTypes() == null
                ? Set.of()
                : item.getSubItemTypes().stream()
                        .map(SubItemTypeResponse::from)
                        .collect(Collectors.toSet());
        return new ItemResponse(
                item.getId(),
                item.getName(),
                item.getImageUrl(),
                item.getPrice(),
                item.getCanteen() != null ? item.getCanteen().getId() : null,
                item.getCategory() != null ? item.getCategory().getId() : null,
                subs,
                item.getIsAvailable());
    }
}
