package com.botmg3002.canteen.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.botmg3002.canteen.event.OrderChangedEvent;
import com.botmg3002.canteen.model.Canteen;
import com.botmg3002.canteen.model.CartItem;
import com.botmg3002.canteen.model.Customer;
import com.botmg3002.canteen.model.Item;
import com.botmg3002.canteen.model.Order;
import com.botmg3002.canteen.model.OrderItem;
import com.botmg3002.canteen.model.OrderStatus;
import com.botmg3002.canteen.model.SubItemType;
import com.botmg3002.canteen.repository.CanteenRepository;
import com.botmg3002.canteen.repository.CartItemRepository;
import com.botmg3002.canteen.repository.CustomerRepository;
import com.botmg3002.canteen.repository.OrderRepository;
import com.botmg3002.canteen.schema.order.OrderRequest;
import com.botmg3002.canteen.schema.order.OrderResponse;

@RequiredArgsConstructor
@Service
@Transactional(readOnly = true)
public class OrderService {

    private static final int MAX_IDEMPOTENCY_KEY_LENGTH = 100;
    private static final int MAX_CANCEL_REASON_LENGTH = 255;

    private final CustomerRepository customerRepository;
    private final CanteenRepository canteenRepository;
    private final OrderRepository orderRepository;
    private final CartItemRepository cartItemRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final ZoneId appZoneId;

    public record CreateOrderResult(OrderResponse order, boolean created) {
    }

    public Optional<Order> findById(Long id) {
        return orderRepository.findById(id);
    }

    public Optional<Order> findByPublicId(UUID publicId) {
        return orderRepository.findByPublicId(publicId);
    }

    public List<Order> findAllByToday() {
        return orderRepository.findAllByToday(appZoneId);
    }

    @Transactional
    public CreateOrderResult save(Long customerId, OrderRequest orderRequest, String idempotencyKey) {
        String normalizedKey = normalizeIdempotencyKey(idempotencyKey);
        if (normalizedKey != null) {
            Optional<Order> existingOrder = orderRepository.findByCustomerIdAndIdempotencyKey(customerId, normalizedKey);
            if (existingOrder.isPresent()) {
                return new CreateOrderResult(OrderResponse.from(existingOrder.get()), false);
            }
        }

        if (orderRequest.cartItemIds() == null || orderRequest.cartItemIds().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cart item IDs must not be empty");
        }

        Canteen canteen = canteenRepository.findById(orderRequest.canteenId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No canteen found"));

        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No customer found"));

        Set<CartItem> cartItems = cartItemRepository.findByCustomerIdAndIdIn(
                customer.getId(), orderRequest.cartItemIds());

        if (cartItems.size() != orderRequest.cartItemIds().size()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "One or more cart items do not exist or do not belong to customer");
        }

        Order order = new Order();
        order.setCanteen(canteen);
        order.setCustomer(customer);
        order.setStatus(OrderStatus.CREATED);
        order.setIdempotencyKey(normalizedKey);

        BigDecimal total = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        int itemCount = 0;
        for (CartItem cartItem : cartItems) {
            Item item = cartItem.getItem();
            if (!item.getCanteen().getId().equals(canteen.getId())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Item " + item.getName() + " does not belong to selected canteen");
            }
            if (!Boolean.TRUE.equals(item.getIsAvailable())) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "Item " + item.getName() + " is currently unavailable");
            }
            SubItemType subItemType = cartItem.getSubItemType();
            if (subItemType != null && !subItemType.getItem().getId().equals(item.getId())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Invalid sub-item type for item " + item.getName());
            }

            int quantity = cartItem.getQuantity();
            OrderItem orderItem = order.addOrderItem(item, subItemType, quantity);

            total = total.add(orderItem.getLineTotal());
            itemCount += quantity;
        }

        order.setTotal(total.setScale(2, RoundingMode.HALF_UP));
        order.setItemCount(itemCount);

        Order newOrder = orderRepository.save(order);
        cartItemRepository.deleteAll(cartItems);

        OrderResponse orderResponse = OrderResponse.from(newOrder);
        eventPublisher.publishEvent(new OrderChangedEvent(orderResponse));
        return new CreateOrderResult(orderResponse, true);
    }

    @Transactional
    public Order updateStatus(
            UUID publicId,
            OrderStatus orderStatus,
            Long staffCanteenId,
            Long actorUserId,
            String reason) {
        Order order = orderRepository.findByPublicId(publicId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No order found with id: " + publicId));

        if (!order.getCanteen().getId().equals(staffCanteenId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Canteen staff cannot modify orders from another canteen");
        }

        if (!order.getStatus().canTransitionTo(orderStatus)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Changing status from " + order.getStatus() + " to " + orderStatus + " is not allowed");
        }

        order.setStatus(orderStatus);
        order.setStatusChangedByUserId(actorUserId);
        if (orderStatus == OrderStatus.CANCELED) {
            order.setCanceledReason(normalizeReason(reason));
        }

        order = orderRepository.save(order);
        eventPublisher.publishEvent(new OrderChangedEvent(OrderResponse.from(order)));
        return order;
    }

    @Transactional
    public Order cancelByCustomer(UUID publicId, Long customerId, Long actorUserId, String reason) {
        Order order = orderRepository.findByPublicId(publicId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No order found with id: " + publicId));

        if (!order.getCustomer().getId().equals(customerId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cannot cancel another customer's order");
        }

        if (!order.getStatus().canCustomerCancel()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Orders with status " + order.getStatus() + " cannot be canceled by the customer");
        }

        order.setStatus(OrderStatus.CANCELED);
        order.setStatusChangedByUserId(actorUserId);
        order.setCanceledReason(normalizeReason(reason));

        order = orderRepository.save(order);
        eventPublisher.publishEvent(new OrderChangedEvent(OrderResponse.from(order)));
        return order;
    }

    public List<Order> findByCustomerHistory(Long customerId) {
        return orderRepository.findHistoryByCustomer(Instant.now().minus(30, ChronoUnit.DAYS), customerId);
    }

    public List<Order> findTodayOrdersByCanteenId(Long canteenId) {
        return orderRepository.findTodayOrdersByCanteenId(canteenId, appZoneId);
    }

    public List<OrderResponse> findTodayOrderByCustomer(Long customerId) {
        return orderRepository.findTodayOrdersByCustomerId(customerId, appZoneId)
                .stream()
                .map(OrderResponse::from)
                .toList();
    }

    public List<OrderResponse> findTodayByOrderStatus(Long canteenId, OrderStatus status) {
        return orderRepository.findTodayByOrderStatus(canteenId, status, appZoneId)
                .stream()
                .map(OrderResponse::from)
                .toList();
    }

    private String normalizeIdempotencyKey(String key) {
        if (key == null || key.isBlank()) {
            return null;
        }
        String trimmed = key.trim();
        if (trimmed.length() > MAX_IDEMPOTENCY_KEY_LENGTH) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Idempotency-Key must be at most " + MAX_IDEMPOTENCY_KEY_LENGTH + " characters");
        }
        return trimmed;
    }

    private String normalizeReason(String reason) {
        if (reason == null || reason.isBlank()) {
            return null;
        }
        String trimmed = reason.trim();
        if (trimmed.length() > MAX_CANCEL_REASON_LENGTH) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cancellation reason must be at most " + MAX_CANCEL_REASON_LENGTH + " characters");
        }
        return trimmed;
    }
}
