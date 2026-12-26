package com.botmg3002.canteen.schema.canteen;

import com.botmg3002.canteen.model.Canteen;

public record CanteenResponse(Long id, String name) {

    public static CanteenResponse from(Canteen canteen) {
        if (canteen == null) {
            return null;
        }
        return new CanteenResponse(canteen.getId(), canteen.getName());
    }
}
