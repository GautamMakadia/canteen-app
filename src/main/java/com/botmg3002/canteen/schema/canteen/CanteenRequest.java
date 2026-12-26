package com.botmg3002.canteen.schema.canteen;

import jakarta.validation.constraints.NotBlank;

import com.botmg3002.canteen.model.Canteen;

public record CanteenRequest(@NotBlank(message = "Canteen name is required") String name) {

    public Canteen toEntity() {
        Canteen canteen = new Canteen();
        canteen.setName(name);
        return canteen;
    }
}
