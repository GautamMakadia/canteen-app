package com.botmg3002.canteen.schema.category;

import com.botmg3002.canteen.model.Category;

public record CategoryResponse(Long id, String name, String imageUrl) {

    public static CategoryResponse from(Category category) {
        if (category == null) {
            return null;
        }
        return new CategoryResponse(category.getId(), category.getName(), category.getImageUrl());
    }
}
