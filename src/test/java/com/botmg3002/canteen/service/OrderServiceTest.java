package com.botmg3002.canteen.service;

import java.math.BigDecimal;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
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
import com.botmg3002.canteen.schema.order.OrderItemResponse;
import com.botmg3002.canteen.schema.order.OrderRequest;
import com.botmg3002.canteen.schema.order.OrderResponse;
import com.botmg3002.canteen.service.OrderService.CreateOrderResult;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock private CustomerRepository customerRepository;
    @Mock private CanteenRepository canteenRepository;
    @Mock private OrderRepository orderRepository;
    @Mock private CartItemRepository cartItemRepository;
    @Mock private ApplicationEventPublisher eventPublisher;

    private OrderService orderService;
    private Canteen canteen;
    private Customer customer;
    private Item coffee;
    private SubItemType extraMilk;

    @BeforeEach
    void setUp() {
        orderService = new OrderService(
                customerRepository,
                canteenRepository,
                orderRepository,
                cartItemRepository,
                eventPublisher,
                ZoneOffset.UTC);

        canteen = new Canteen();
        canteen.setId(1L);
        canteen.setName("Main Canteen");

        customer = new Customer();
        customer.setId(10L);
        customer.setName("John");

        coffee = new Item();
        coffee.setId(100L);
        coffee.setName("Coffee");
        coffee.setPrice(new BigDecimal("49.50"));
        coffee.setIsAvailable(true);
        coffee.setCanteen(canteen);

        extraMilk = new SubItemType();
        extraMilk.setId(200L);
        extraMilk.setName("Extra Milk");
        extraMilk.setExtraPrice(new BigDecimal("10.25"));
        extraMilk.setItem(coffee);
    }

    @Test
    void saveForcesCreatedStatusSnapshotsPricesComputesDecimalTotalAndPublishesEvent() {
        CartItem cartItem = new CartItem(500L, customer, coffee, extraMilk, 2);
        OrderRequest request = new OrderRequest(1L, 999L, 999, OrderStatus.COMPLETED, Set.of(500L));

        when(canteenRepository.findById(1L)).thenReturn(Optional.of(canteen));
        when(customerRepository.findById(10L)).thenReturn(Optional.of(customer));
        when(cartItemRepository.findByCustomerIdAndIdIn(10L, Set.of(500L))).thenReturn(Set.of(cartItem));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> {
            Order o = inv.getArgument(0);
            o.setId(77L);
            return o;
        });

        CreateOrderResult result = orderService.save(10L, request, "idem-123");
        assertTrue(result.created());

        ArgumentCaptor<Order> captor = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository).save(captor.capture());
        Order saved = captor.getValue();
        assertEquals(OrderStatus.CREATED, saved.getStatus());
        assertEquals(new BigDecimal("119.50"), saved.getTotal());
        assertEquals(2, saved.getItemCount());
        assertEquals("idem-123", saved.getIdempotencyKey());

        OrderItem savedItem = saved.getOrderItems().iterator().next();
        assertEquals("Coffee", savedItem.getItemName());
        assertEquals(new BigDecimal("49.50"), savedItem.getUnitPrice());
        assertEquals("Extra Milk", savedItem.getSubItemName());
        assertEquals(new BigDecimal("10.25"), savedItem.getSubItemExtraPrice());
        assertEquals(new BigDecimal("119.50"), savedItem.getLineTotal());

        // Mutate live catalog values and verify response still reflects purchase-time snapshots.
        coffee.setName("Renamed Coffee");
        coffee.setPrice(new BigDecimal("99.00"));
        extraMilk.setName("Oat Milk");
        extraMilk.setExtraPrice(new BigDecimal("25.00"));
        OrderItemResponse snapshotResponse = OrderItemResponse.from(savedItem);
        assertEquals("Coffee", snapshotResponse.name());
        assertEquals(new BigDecimal("49.50"), snapshotResponse.price());
        assertEquals("Extra Milk", snapshotResponse.subItemName());
        assertEquals(new BigDecimal("10.25"), snapshotResponse.subItemExtraPrice());
        assertEquals(new BigDecimal("119.50"), snapshotResponse.lineTotal());

        OrderResponse response = result.order();
        assertEquals(77L, response.id());
        assertEquals(new BigDecimal("119.50"), response.total());
        assertEquals(1L, response.canteenId());
        assertEquals(10L, response.customerId());

        verify(cartItemRepository).deleteAll(Set.of(cartItem));
        verify(eventPublisher).publishEvent(any(OrderChangedEvent.class));
    }

    @Test
    void saveReturnsExistingOrderOnIdempotencyKeyReplay() {
        Order existing = new Order();
        existing.setId(77L);
        existing.setCanteen(canteen);
        existing.setCustomer(customer);
        existing.setStatus(OrderStatus.CREATED);
        existing.setTotal(new BigDecimal("119.50"));
        existing.setItemCount(2);

        when(orderRepository.findByCustomerIdAndIdempotencyKey(10L, "idem-123"))
                .thenReturn(Optional.of(existing));

        OrderRequest request = new OrderRequest(1L, null, 0, null, Set.of(500L));
        CreateOrderResult result = orderService.save(10L, request, "  idem-123  ");

        assertFalse(result.created());
        assertEquals(77L, result.order().id());
        verify(orderRepository, never()).save(any());
        verify(cartItemRepository, never()).deleteAll(any());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void saveRejectsTooLongIdempotencyKey() {
        OrderRequest request = new OrderRequest(1L, null, 0, null, Set.of(500L));
        String tooLong = "k".repeat(101);
        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class, () -> orderService.save(10L, request, tooLong));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void saveTreatsBlankIdempotencyKeyAsNull() {
        CartItem cartItem = new CartItem(500L, customer, coffee, null, 1);
        OrderRequest request = new OrderRequest(1L, null, 0, null, Set.of(500L));

        when(canteenRepository.findById(1L)).thenReturn(Optional.of(canteen));
        when(customerRepository.findById(10L)).thenReturn(Optional.of(customer));
        when(cartItemRepository.findByCustomerIdAndIdIn(10L, Set.of(500L))).thenReturn(Set.of(cartItem));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        orderService.save(10L, request, "   ");

        ArgumentCaptor<Order> captor = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository).save(captor.capture());
        assertNull(captor.getValue().getIdempotencyKey());
    }

    @Test
    void saveRejectsEmptyCartItems() {
        OrderRequest request = new OrderRequest(1L, null, 0, null, Set.of());
        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class, () -> orderService.save(10L, request, null));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void saveRejectsCrossCanteenItem() {
        Canteen other = new Canteen();
        other.setId(2L);
        coffee.setCanteen(other);
        CartItem cartItem = new CartItem(500L, customer, coffee, null, 1);
        OrderRequest request = new OrderRequest(1L, null, 0, null, Set.of(500L));

        when(canteenRepository.findById(1L)).thenReturn(Optional.of(canteen));
        when(customerRepository.findById(10L)).thenReturn(Optional.of(customer));
        when(cartItemRepository.findByCustomerIdAndIdIn(10L, Set.of(500L))).thenReturn(Set.of(cartItem));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class, () -> orderService.save(10L, request, null));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void saveRejectsUnavailableItem() {
        coffee.setIsAvailable(false);
        CartItem cartItem = new CartItem(500L, customer, coffee, null, 1);
        OrderRequest request = new OrderRequest(1L, null, 0, null, Set.of(500L));

        when(canteenRepository.findById(1L)).thenReturn(Optional.of(canteen));
        when(customerRepository.findById(10L)).thenReturn(Optional.of(customer));
        when(cartItemRepository.findByCustomerIdAndIdIn(10L, Set.of(500L))).thenReturn(Set.of(cartItem));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class, () -> orderService.save(10L, request, null));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void saveRejectsInvalidSubItemType() {
        Item otherItem = new Item();
        otherItem.setId(999L);
        extraMilk.setItem(otherItem);
        CartItem cartItem = new CartItem(500L, customer, coffee, extraMilk, 1);
        OrderRequest request = new OrderRequest(1L, null, 0, null, Set.of(500L));

        when(canteenRepository.findById(1L)).thenReturn(Optional.of(canteen));
        when(customerRepository.findById(10L)).thenReturn(Optional.of(customer));
        when(cartItemRepository.findByCustomerIdAndIdIn(10L, Set.of(500L))).thenReturn(Set.of(cartItem));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class, () -> orderService.save(10L, request, null));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void saveRejectsForeignOrMissingCartItem() {
        OrderRequest request = new OrderRequest(1L, null, 0, null, Set.of(500L, 501L));
        CartItem cartItem = new CartItem(500L, customer, coffee, null, 1);

        when(canteenRepository.findById(1L)).thenReturn(Optional.of(canteen));
        when(customerRepository.findById(10L)).thenReturn(Optional.of(customer));
        when(cartItemRepository.findByCustomerIdAndIdIn(10L, Set.of(500L, 501L))).thenReturn(Set.of(cartItem));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class, () -> orderService.save(10L, request, null));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void updateStatusRejectsDifferentCanteenStaff() {
        UUID orderPublicId = UUID.randomUUID();
        Order order = new Order();
        order.setId(77L);
        order.setPublicId(orderPublicId);
        order.setCanteen(canteen);
        order.setStatus(OrderStatus.CREATED);

        when(orderRepository.findByPublicId(orderPublicId)).thenReturn(Optional.of(order));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> orderService.updateStatus(orderPublicId, OrderStatus.PREPARING, 2L, 99L, null));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }

    @Test
    void updateStatusRejectsInvalidTransition() {
        UUID orderPublicId = UUID.randomUUID();
        Order order = new Order();
        order.setId(77L);
        order.setPublicId(orderPublicId);
        order.setCanteen(canteen);
        order.setStatus(OrderStatus.CREATED);

        when(orderRepository.findByPublicId(orderPublicId)).thenReturn(Optional.of(order));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> orderService.updateStatus(orderPublicId, OrderStatus.COMPLETED, 1L, 99L, null));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void updateStatusRecordsActorAndCancelReason() {
        UUID orderPublicId = UUID.randomUUID();
        Order order = new Order();
        order.setId(77L);
        order.setPublicId(orderPublicId);
        order.setCanteen(canteen);
        order.setCustomer(customer);
        order.setStatus(OrderStatus.PREPARING);
        order.setTotal(new BigDecimal("50.00"));

        when(orderRepository.findByPublicId(orderPublicId)).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        Order updated = orderService.updateStatus(orderPublicId, OrderStatus.CANCELED, 1L, 42L, "  Out of milk  ");

        assertEquals(OrderStatus.CANCELED, updated.getStatus());
        assertEquals(42L, updated.getStatusChangedByUserId());
        assertEquals("Out of milk", updated.getCanceledReason());
        verify(eventPublisher).publishEvent(any(OrderChangedEvent.class));
    }

    @Test
    void cancelByCustomerCancelsCreatedOrder() {
        UUID orderPublicId = UUID.randomUUID();
        Order order = new Order();
        order.setId(77L);
        order.setPublicId(orderPublicId);
        order.setCanteen(canteen);
        order.setCustomer(customer);
        order.setStatus(OrderStatus.CREATED);
        order.setTotal(new BigDecimal("50.00"));

        when(orderRepository.findByPublicId(orderPublicId)).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        Order canceled = orderService.cancelByCustomer(orderPublicId, 10L, 1001L, "Changed mind");

        assertEquals(OrderStatus.CANCELED, canceled.getStatus());
        assertEquals(1001L, canceled.getStatusChangedByUserId());
        assertEquals("Changed mind", canceled.getCanceledReason());
        verify(eventPublisher).publishEvent(any(OrderChangedEvent.class));
    }

    @Test
    void cancelByCustomerRejectsAnotherCustomersOrder() {
        UUID orderPublicId = UUID.randomUUID();
        Customer other = new Customer();
        other.setId(99L);
        Order order = new Order();
        order.setId(77L);
        order.setPublicId(orderPublicId);
        order.setCustomer(other);
        order.setStatus(OrderStatus.CREATED);

        when(orderRepository.findByPublicId(orderPublicId)).thenReturn(Optional.of(order));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> orderService.cancelByCustomer(orderPublicId, 10L, 1001L, null));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }

    @Test
    void cancelByCustomerRejectsOrderAlreadyPreparing() {
        UUID orderPublicId = UUID.randomUUID();
        Order order = new Order();
        order.setId(77L);
        order.setPublicId(orderPublicId);
        order.setCustomer(customer);
        order.setStatus(OrderStatus.PREPARING);

        when(orderRepository.findByPublicId(orderPublicId)).thenReturn(Optional.of(order));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> orderService.cancelByCustomer(orderPublicId, 10L, 1001L, "Too late"));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }
}
