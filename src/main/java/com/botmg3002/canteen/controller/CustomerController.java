package com.botmg3002.canteen.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.botmg3002.canteen.schema.customer.CustomerResponse;
import com.botmg3002.canteen.security.AuthenticatedUser;
import com.botmg3002.canteen.service.CustomerService;

@RequiredArgsConstructor
@RestController
@RequestMapping("/customer")
public class CustomerController {

    private final CustomerService customerService;

    @GetMapping("/me")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<CustomerResponse> me(@AuthenticationPrincipal AuthenticatedUser user) {
        return customerService.findByUserId(user.customerId())
                .map(customer -> ResponseEntity.ok(CustomerResponse.from(customer)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
