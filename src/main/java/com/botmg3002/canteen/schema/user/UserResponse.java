package com.botmg3002.canteen.schema.user;

import com.botmg3002.canteen.model.User;
import com.botmg3002.canteen.model.UserRole;

public record UserResponse(Long id, String email, UserRole role) {

    public static UserResponse from(User user) {
        if (user == null) {
            return null;
        }
        return new UserResponse(user.getId(), user.getEmail(), user.getRole());
    }
}
