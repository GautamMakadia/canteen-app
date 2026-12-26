package com.botmg3002.canteen.schema.category;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import com.botmg3002.canteen.model.Canteen;
import com.botmg3002.canteen.model.Category;

public record CategoryRequest(
        @NotBlank(message = "Category name is required")
        String name,

        @NotNull(message = "canteenId is required")
        Long canteenId,

        String imageUrl
) {
    public Category toEntity() {
        Category category = new Category();
        category.setName(name);
        category.setImageUrl(imageUrl);
        Canteen canteen = new Canteen();
        canteen.setId(canteenId);
        category.setCanteen(canteen);
        return category;
    }
}
