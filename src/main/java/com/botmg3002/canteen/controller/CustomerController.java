package com.botmg3002.canteen.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.botmg3002.canteen.model.User;
import com.botmg3002.canteen.schema.customer.CustomerResponse;
import com.botmg3002.canteen.service.CustomerService;

@RequiredArgsConstructor
@RestController
@RequestMapping("/customer")
public class CustomerController {

    private final CustomerService customerService;

    @GetMapping("/me")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<CustomerResponse> me(Authentication authentication) {
        User user = (User) authentication.getPrincipal();
        return customerService.findByUserId(user.getId())
                .map(customer -> ResponseEntity.ok(CustomerResponse.from(customer)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
