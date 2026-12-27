package com.botmg3002.canteen.controller;

import java.util.List;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.botmg3002.canteen.model.CartItem;
import com.botmg3002.canteen.model.Customer;
import com.botmg3002.canteen.schema.cart.CartItemRemoveResponse;
import com.botmg3002.canteen.schema.cart.CartItemRequest;
import com.botmg3002.canteen.schema.cart.CartItemResponse;
import com.botmg3002.canteen.security.AuthenticatedUser;
import com.botmg3002.canteen.service.CartItemService;
import com.botmg3002.canteen.service.CustomerService;

@RequiredArgsConstructor
@RestController
@RequestMapping("/cart")
@PreAuthorize("@authz.hasCustomerProfile(principal)")
public class CartController {

    private final CartItemService cartItemService;
    private final CustomerService customerService;

    @PostMapping("/add")
    public ResponseEntity<CartItemResponse> addToCart(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody CartItemRequest cartItemRequest) {
        Customer customer = customerService.findByUserId(user.userId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No customer found"));
        CartItem cartItem = cartItemService.addToCart(customer, cartItemRequest);
        return ResponseEntity.ok(CartItemResponse.from(cartItem));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<CartItemRemoveResponse> removeCartItem(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long id) {
        Customer customer = customerService.findByUserId(user.userId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No customer found"));
        Integer quantity = cartItemService.removeCartItem(customer, id);
        return ResponseEntity.ok(new CartItemRemoveResponse(
                quantity == 0 ? "Item Deleted" : "Item Removed", quantity));
    }

    @GetMapping
    public ResponseEntity<List<CartItemResponse>> findByCustomer(@AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(
                cartItemService.findByCustomerId(user.customerId()).stream()
                        .map(CartItemResponse::from)
                        .toList());
    }

    @GetMapping("/canteen/{canteenId}")
    public ResponseEntity<List<CartItemResponse>> findByCanteenId(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long canteenId) {
        return ResponseEntity.ok(
                cartItemService.findByCustomerIdAndCanteenId(user.customerId(), canteenId).stream()
                        .map(CartItemResponse::from)
                        .toList());
    }
}
