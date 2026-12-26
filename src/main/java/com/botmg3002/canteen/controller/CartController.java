package com.botmg3002.canteen.controller;

import java.util.List;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.botmg3002.canteen.model.CartItem;
import com.botmg3002.canteen.model.Customer;
import com.botmg3002.canteen.model.User;
import com.botmg3002.canteen.schema.cart.CartItemRemoveResponse;
import com.botmg3002.canteen.schema.cart.CartItemRequest;
import com.botmg3002.canteen.schema.cart.CartItemResponse;
import com.botmg3002.canteen.security.AccessGuard;
import com.botmg3002.canteen.service.CartItemService;

@RequiredArgsConstructor
@RestController
@RequestMapping("/cart")
public class CartController {

    private final CartItemService cartItemService;
    private final AccessGuard accessGuard;

    @PostMapping("/add")
    public ResponseEntity<CartItemResponse> addToCart(
            Authentication authentication,
            @Valid @RequestBody CartItemRequest cartItemRequest) {
        Customer customer = accessGuard.requireCustomer((User) authentication.getPrincipal());
        CartItem cartItem = cartItemService.addToCart(customer, cartItemRequest);
        return ResponseEntity.ok(CartItemResponse.from(cartItem));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<CartItemRemoveResponse> removeCartItem(
            Authentication authentication,
            @PathVariable Long id) {
        Customer customer = accessGuard.requireCustomer((User) authentication.getPrincipal());
        Integer quantity = cartItemService.removeCartItem(customer, id);
        return ResponseEntity.ok(new CartItemRemoveResponse(
                quantity == 0 ? "Item Deleted" : "Item Removed", quantity));
    }

    @GetMapping
    public ResponseEntity<List<CartItemResponse>> findByCustomer(Authentication authentication) {
        Customer customer = accessGuard.requireCustomer((User) authentication.getPrincipal());
        return ResponseEntity.ok(
                cartItemService.findByCustomerId(customer.getId()).stream()
                        .map(CartItemResponse::from)
                        .toList());
    }

    @GetMapping("/canteen/{canteenId}")
    public ResponseEntity<List<CartItemResponse>> findByCanteenId(
            Authentication authentication,
            @PathVariable Long canteenId) {
        Customer customer = accessGuard.requireCustomer((User) authentication.getPrincipal());
        return ResponseEntity.ok(
                cartItemService.findByCustomerIdAndCanteenId(customer.getId(), canteenId).stream()
                        .map(CartItemResponse::from)
                        .toList());
    }
}
