package com.botmg3002.canteen.security;

import org.springframework.stereotype.Component;

import com.botmg3002.canteen.model.UserRole;

@Component("authz")
public class AuthorizationService {

    public boolean hasAssignedCanteen(AuthenticatedUser user) {
        return user != null && user.role() == UserRole.CANTEEN_STAFF && user.canteenId() != null;
    }

    public boolean ownsCanteen(AuthenticatedUser user, Long canteenId) {
        return hasAssignedCanteen(user) && user.canteenId().equals(canteenId);
    }

    public boolean hasCustomerProfile(AuthenticatedUser user) {
        return user != null && user.role() == UserRole.CUSTOMER && user.customerId() != null;
    }
}
