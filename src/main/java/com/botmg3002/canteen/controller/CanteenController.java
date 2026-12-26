package com.botmg3002.canteen.controller;

import java.net.URI;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.botmg3002.canteen.model.User;
import com.botmg3002.canteen.schema.canteen.CanteenRequest;
import com.botmg3002.canteen.schema.canteen.CanteenResponse;
import com.botmg3002.canteen.schema.category.CategoryResponse;
import com.botmg3002.canteen.schema.item.ItemResponse;
import com.botmg3002.canteen.schema.order.OrderResponse;
import com.botmg3002.canteen.security.AccessGuard;
import com.botmg3002.canteen.service.CanteenService;
import com.botmg3002.canteen.service.OrderService;

@RequiredArgsConstructor
@RestController
@RequestMapping("/canteen")
public class CanteenController {

    private final OrderService orderService;
    private final CanteenService canteenService;
    private final AccessGuard accessGuard;

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<CanteenResponse> create(@Valid @RequestBody CanteenRequest canteenRequest) {
        var canteen = canteenService.save(canteenRequest.toEntity());
        return ResponseEntity.created(URI.create("/canteen/" + canteen.getId()))
                .body(CanteenResponse.from(canteen));
    }

    @GetMapping
    public ResponseEntity<List<CanteenResponse>> findAll() {
        return ResponseEntity.ok(
                canteenService.findAll().stream()
                        .map(CanteenResponse::from)
                        .toList());
    }

    @GetMapping("/{id}")
    public ResponseEntity<CanteenResponse> findById(@PathVariable Long id) {
        return canteenService.findById(id)
                .map(canteen -> ResponseEntity.ok(CanteenResponse.from(canteen)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/{id}/items")
    public ResponseEntity<Set<ItemResponse>> findItemsByCanteen(@PathVariable Long id) {
        return canteenService.findById(id)
                .map(canteen -> ResponseEntity.ok(
                        canteen.getItems().stream()
                                .map(ItemResponse::from)
                                .collect(Collectors.toSet())))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/{id}/category")
    public ResponseEntity<Set<CategoryResponse>> findCategories(@PathVariable Long id) {
        return canteenService.findById(id)
                .map(canteen -> ResponseEntity.ok(
                        canteen.getCategories().stream()
                                .map(CategoryResponse::from)
                                .collect(Collectors.toSet())))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/{id}/order/today")
    public ResponseEntity<List<OrderResponse>> findTodayOrders(
            Authentication authentication,
            @PathVariable("id") Long canteenId) {
        accessGuard.assertAdminOwnsCanteen((User) authentication.getPrincipal(), canteenId);
        return ResponseEntity.ok(
                orderService.findTodayOrdersByCanteenId(canteenId).stream()
                        .map(OrderResponse::from)
                        .toList());
    }
}
