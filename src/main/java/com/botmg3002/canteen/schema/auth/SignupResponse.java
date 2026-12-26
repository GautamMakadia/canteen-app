package com.botmg3002.canteen.schema.auth;

import com.botmg3002.canteen.model.UserRole;

public record SignupResponse(Long id, String name, Long phone, String email, UserRole role) {
}
