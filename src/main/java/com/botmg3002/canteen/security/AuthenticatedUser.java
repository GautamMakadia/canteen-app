package com.botmg3002.canteen.security;

import com.botmg3002.canteen.model.UserRole;

public record AuthenticatedUser(
        Long userId,
        String email,
        UserRole role,
        Long customerId,
        Long staffId,
        Long canteenId) {
}
