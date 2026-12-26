package com.botmg3002.canteen.service;

import java.math.BigDecimal;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.botmg3002.canteen.model.Canteen;
import com.botmg3002.canteen.model.CartItem;
import com.botmg3002.canteen.model.Customer;
import com.botmg3002.canteen.model.Item;
import com.botmg3002.canteen.model.SubItemType;
import com.botmg3002.canteen.repository.CartItemRepository;
import com.botmg3002.canteen.repository.CustomerRepository;
import com.botmg3002.canteen.repository.ItemRepository;
import com.botmg3002.canteen.repository.SubItemTypeRepository;
import com.botmg3002.canteen.schema.cart.CartItemRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CartItemServiceTest {

    @Mock private CartItemRepository cartItemRepository;
    @Mock private ItemRepository itemRepository;
    @Mock private SubItemTypeRepository subItemTypeRepository;
    @Mock private CustomerRepository customerRepository;

    @InjectMocks private CartItemService cartItemService;

    private Customer customer;
    private Canteen canteen;
    private Item coffee;

    @BeforeEach
    void setUp() {
        customer = new Customer();
        customer.setId(10L);

        canteen = new Canteen();
        canteen.setId(1L);

        coffee = new Item();
        coffee.setId(100L);
        coffee.setIsAvailable(true);
        coffee.setCanteen(canteen);
    }

    @Test
    void addToCartRejectsNonPositiveQuantity() {
        CartItemRequest req = new CartItemRequest(100L, null, 0);
        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class, () -> cartItemService.addToCart(customer, req));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void addToCartRejectsUnavailableItem() {
        coffee.setIsAvailable(false);
        when(itemRepository.findById(100L)).thenReturn(Optional.of(coffee));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class, () -> cartItemService.addToCart(customer, new CartItemRequest(100L, null, 1)));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void addToCartRejectsItemFromDifferentCanteenThanExistingCart() {
        when(itemRepository.findById(100L)).thenReturn(Optional.of(coffee));
        when(cartItemRepository.existsByCustomerIdAndItemCanteenIdNot(10L, 1L)).thenReturn(true);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class, () -> cartItemService.addToCart(customer, new CartItemRequest(100L, null, 1)));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void addToCartRejectsSubItemFromDifferentItem() {
        Item tea = new Item();
        tea.setId(101L);
        SubItemType ginger = new SubItemType(200L, "Ginger", new BigDecimal("5.00"), tea);

        when(itemRepository.findById(100L)).thenReturn(Optional.of(coffee));
        when(subItemTypeRepository.findById(200L)).thenReturn(Optional.of(ginger));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class, () -> cartItemService.addToCart(customer, new CartItemRequest(100L, 200L, 1)));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void addToCartAddsRequestedDeltaToExistingItem() {
        CartItem existing = new CartItem(50L, customer, coffee, null, 2);
        when(itemRepository.findById(100L)).thenReturn(Optional.of(coffee));
        when(cartItemRepository.findCartItem(10L, 100L, null)).thenReturn(Optional.of(existing));
        when(cartItemRepository.save(any(CartItem.class))).thenAnswer(inv -> inv.getArgument(0));

        CartItem result = cartItemService.addToCart(customer, new CartItemRequest(100L, null, 3));
        assertEquals(5, result.getQuantity());
    }

    @Test
    void removeCartItemDeletesWhenQuantityIsOne() {
        CartItem existing = new CartItem(50L, customer, coffee, null, 1);
        when(cartItemRepository.findByIdAndCustomerId(50L, 10L)).thenReturn(Optional.of(existing));

        Integer remaining = cartItemService.removeCartItem(customer, 50L);
        assertEquals(0, remaining);
        verify(cartItemRepository).delete(existing);
    }
}
