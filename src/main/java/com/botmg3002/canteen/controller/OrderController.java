package com.botmg3002.canteen.controller;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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
import com.botmg3002.canteen.model.Order;
import com.botmg3002.canteen.model.OrderStatus;
import com.botmg3002.canteen.model.UserRole;
import com.botmg3002.canteen.schema.order.CancelOrderRequest;
import com.botmg3002.canteen.schema.order.OrderRequest;
import com.botmg3002.canteen.schema.order.OrderResponse;
import com.botmg3002.canteen.security.AuthenticatedUser;
import com.botmg3002.canteen.service.OrderService;
import com.botmg3002.canteen.service.OrderService.CreateOrderResult;

@RequiredArgsConstructor
@RestController
@RequestMapping("/order")
public class OrderController {

    private final OrderPublisher orderPublisher;
    private final OrderService orderService;

    @GetMapping("/{publicId}")
    public ResponseEntity<OrderResponse> findByPublicId(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID publicId) {
        Order order = orderService.findByPublicId(publicId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));

        if (user.role() == UserRole.CANTEEN_STAFF) {
            if (user.canteenId() == null || !order.getCanteen().getId().equals(user.canteenId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Canteen staff cannot access another canteen");
            }
        } else {
            if (user.customerId() == null || !order.getCustomer().getId().equals(user.customerId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cannot view another customer's order");
            }
        }

        return ResponseEntity.ok(OrderResponse.from(order));
    }

    @PreAuthorize("@authz.hasCustomerProfile(principal)")
    @PostMapping
    public ResponseEntity<OrderResponse> createOrder(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody OrderRequest orderRequest) {
        CreateOrderResult result = orderService.save(user.customerId(), orderRequest, idempotencyKey);
        if (!result.created()) {
            return ResponseEntity.ok(result.order());
        }
        return ResponseEntity.created(URI.create("/order/" + result.order().publicId()))
                .body(result.order());
    }

    @PreAuthorize("@authz.hasAssignedCanteen(principal)")
    @PutMapping("/{publicId}/status/{status}")
    public ResponseEntity<OrderResponse> updateStatus(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID publicId,
            @PathVariable OrderStatus status,
            @Valid @RequestBody(required = false) CancelOrderRequest request) {
        String reason = request == null ? null : request.reason();
        Order order = orderService.updateStatus(publicId, status, user.canteenId(), user.userId(), reason);
        return ResponseEntity.ok(OrderResponse.from(order));
    }

    @PreAuthorize("@authz.hasCustomerProfile(principal)")
    @PostMapping("/{publicId}/cancel")
    public ResponseEntity<OrderResponse> cancelOrder(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID publicId,
            @Valid @RequestBody(required = false) CancelOrderRequest request) {
        String reason = request == null ? null : request.reason();
        Order order = orderService.cancelByCustomer(publicId, user.customerId(), user.userId(), reason);
        return ResponseEntity.ok(OrderResponse.from(order));
    }

    @PreAuthorize("@authz.hasAssignedCanteen(principal)")
    @GetMapping("/today")
    public ResponseEntity<List<OrderResponse>> findTodayOrders(@AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(
                orderService.findTodayOrdersByCanteenId(user.canteenId()).stream()
                        .map(OrderResponse::from)
                        .toList());
    }

    @PreAuthorize("@authz.hasCustomerProfile(principal)")
    @GetMapping("/customer/today")
    public ResponseEntity<List<OrderResponse>> findTodayOrder(@AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(orderService.findTodayOrderByCustomer(user.customerId()));
    }

    @PreAuthorize("@authz.hasCustomerProfile(principal)")
    @GetMapping("/history")
    public ResponseEntity<List<OrderResponse>> getOrderHistory(@AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(
                orderService.findByCustomerHistory(user.customerId()).stream()
                        .map(OrderResponse::from)
                        .toList());
    }

    @PreAuthorize("@authz.hasAssignedCanteen(principal)")
    @GetMapping("/status/{status}")
    public ResponseEntity<List<OrderResponse>> findByStatusInToday(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable OrderStatus status) {
        return ResponseEntity.ok(orderService.findTodayByOrderStatus(user.canteenId(), status));
    }

    @PreAuthorize("@authz.hasAssignedCanteen(principal)")
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter createdOrdersStream(@AuthenticationPrincipal AuthenticatedUser user) {
        return orderPublisher.subscribeCanteen(user.canteenId());
    }

    @PreAuthorize("@authz.hasCustomerProfile(principal)")
    @GetMapping(value = "/stream/customer", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamCustomerOrders(@AuthenticationPrincipal AuthenticatedUser user) {
        return orderPublisher.subscribeCustomer(user.customerId());
    }
}
