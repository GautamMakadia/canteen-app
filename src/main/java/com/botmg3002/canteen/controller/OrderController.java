package com.botmg3002.canteen.controller;

import java.net.URI;
import java.util.List;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.botmg3002.canteen.event.OrderPublisher;
import com.botmg3002.canteen.model.Customer;
import com.botmg3002.canteen.model.Order;
import com.botmg3002.canteen.model.OrderStatus;
import com.botmg3002.canteen.model.User;
import com.botmg3002.canteen.model.UserRole;
import com.botmg3002.canteen.schema.order.CancelOrderRequest;
import com.botmg3002.canteen.schema.order.OrderRequest;
import com.botmg3002.canteen.schema.order.OrderResponse;
import com.botmg3002.canteen.security.AccessGuard;
import com.botmg3002.canteen.service.OrderService;
import com.botmg3002.canteen.service.OrderService.CreateOrderResult;

@RequiredArgsConstructor
@RestController
@RequestMapping("/order")
public class OrderController {

    private final OrderPublisher orderPublisher;
    private final OrderService orderService;
    private final AccessGuard accessGuard;

    @GetMapping("/{id}")
    public ResponseEntity<OrderResponse> findById(Authentication authentication, @PathVariable Long id) {
        User user = (User) authentication.getPrincipal();
        Order order = orderService.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));

        if (user.getRole() == UserRole.ADMIN) {
            accessGuard.assertAdminOwnsCanteen(user, order.getCanteen().getId());
        } else {
            Customer customer = accessGuard.requireCustomer(user);
            if (!order.getCustomer().getId().equals(customer.getId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cannot view another customer's order");
            }
        }

        return ResponseEntity.ok(OrderResponse.from(order));
    }

    @PreAuthorize("hasRole('CUSTOMER')")
    @PostMapping
    public ResponseEntity<OrderResponse> createOrder(
            Authentication authentication,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody OrderRequest orderRequest) {
        Customer customer = accessGuard.requireCustomer((User) authentication.getPrincipal());
        CreateOrderResult result = orderService.save(customer.getId(), orderRequest, idempotencyKey);
        if (!result.created()) {
            return ResponseEntity.ok(result.order());
        }
        return ResponseEntity.created(URI.create("/order/" + result.order().id()))
                .body(result.order());
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{orderId}/status/{status}")
    public ResponseEntity<OrderResponse> updateStatus(
            Authentication authentication,
            @PathVariable Long orderId,
            @PathVariable OrderStatus status,
            @Valid @RequestBody(required = false) CancelOrderRequest request) {
        User user = (User) authentication.getPrincipal();
        Long adminCanteenId = accessGuard.requireAdminCanteenId(user);
        String reason = request == null ? null : request.reason();
        Order order = orderService.updateStatus(orderId, status, adminCanteenId, user.getId(), reason);
        return ResponseEntity.ok(OrderResponse.from(order));
    }

    @PreAuthorize("hasRole('CUSTOMER')")
    @PostMapping("/{orderId}/cancel")
    public ResponseEntity<OrderResponse> cancelOrder(
            Authentication authentication,
            @PathVariable Long orderId,
            @Valid @RequestBody(required = false) CancelOrderRequest request) {
        User user = (User) authentication.getPrincipal();
        Customer customer = accessGuard.requireCustomer(user);
        String reason = request == null ? null : request.reason();
        Order order = orderService.cancelByCustomer(orderId, customer.getId(), user.getId(), reason);
        return ResponseEntity.ok(OrderResponse.from(order));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/today")
    public ResponseEntity<List<OrderResponse>> findTodayOrders(Authentication authentication) {
        Long adminCanteenId = accessGuard.requireAdminCanteenId((User) authentication.getPrincipal());
        return ResponseEntity.ok(
                orderService.findTodayOrdersByCanteenId(adminCanteenId).stream()
                        .map(OrderResponse::from)
                        .toList());
    }

    @PreAuthorize("hasRole('CUSTOMER')")
    @GetMapping("/customer/today")
    public ResponseEntity<List<OrderResponse>> findTodayOrder(Authentication authentication) {
        Customer customer = accessGuard.requireCustomer((User) authentication.getPrincipal());
        return ResponseEntity.ok(orderService.findTodayOrderByCustomer(customer.getId()));
    }

    @PreAuthorize("hasRole('CUSTOMER')")
    @GetMapping("/history")
    public ResponseEntity<List<OrderResponse>> getOrderHistory(Authentication authentication) {
        Customer customer = accessGuard.requireCustomer((User) authentication.getPrincipal());
        return ResponseEntity.ok(
                orderService.findByCustomerHistory(customer.getId()).stream()
                        .map(OrderResponse::from)
                        .toList());
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/status/{status}")
    public ResponseEntity<List<OrderResponse>> findByStatusInToday(
            Authentication authentication,
            @PathVariable OrderStatus status) {
        Long canteenId = accessGuard.requireAdminCanteenId((User) authentication.getPrincipal());
        return ResponseEntity.ok(orderService.findTodayByOrderStatus(canteenId, status));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter createdOrdersStream(Authentication authentication) {
        Long canteenId = accessGuard.requireAdminCanteenId((User) authentication.getPrincipal());
        return orderPublisher.subscribeCanteen(canteenId);
    }

    @PreAuthorize("hasRole('CUSTOMER')")
    @GetMapping(value = "/stream/customer", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamCustomerOrders(Authentication authentication) {
        Customer customer = accessGuard.requireCustomer((User) authentication.getPrincipal());
        return orderPublisher.subscribeCustomer(customer.getId());
    }
}
