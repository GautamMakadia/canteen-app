package com.botmg3002.canteen.security;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import com.botmg3002.canteen.model.Admin;
import com.botmg3002.canteen.model.Customer;
import com.botmg3002.canteen.model.User;
import com.botmg3002.canteen.model.UserRole;
import com.botmg3002.canteen.repository.AdminRepository;
import com.botmg3002.canteen.repository.CustomerRepository;

@RequiredArgsConstructor
@Component
public class AccessGuard {

    private final AdminRepository adminRepository;
    private final CustomerRepository customerRepository;

    public Admin requireAdmin(User user) {
        if (user == null || user.getRole() != UserRole.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin role required");
        }
        return adminRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin profile not found"));
    }

    public Long requireAdminCanteenId(User user) {
        Admin admin = requireAdmin(user);
        if (admin.getCanteen() == null || admin.getCanteen().getId() == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin is not assigned to a canteen");
        }
        return admin.getCanteen().getId();
    }

    public void assertAdminOwnsCanteen(User user, Long canteenId) {
        Long adminCanteenId = requireAdminCanteenId(user);
        if (!adminCanteenId.equals(canteenId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin cannot access another canteen");
        }
    }

    public Customer requireCustomer(User user) {
        if (user == null || user.getRole() != UserRole.CUSTOMER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Customer role required");
        }
        return customerRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No customer found"));
    }
}
