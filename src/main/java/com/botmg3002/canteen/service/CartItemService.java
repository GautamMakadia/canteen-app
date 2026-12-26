package com.botmg3002.canteen.service;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.botmg3002.canteen.model.CartItem;
import com.botmg3002.canteen.model.Customer;
import com.botmg3002.canteen.model.Item;
import com.botmg3002.canteen.model.SubItemType;
import com.botmg3002.canteen.repository.CartItemRepository;
import com.botmg3002.canteen.repository.CustomerRepository;
import com.botmg3002.canteen.repository.ItemRepository;
import com.botmg3002.canteen.repository.SubItemTypeRepository;
import com.botmg3002.canteen.schema.cart.CartItemRequest;

@RequiredArgsConstructor
@Service
@Transactional
public class CartItemService {

    private final CartItemRepository cartItemRepository;
    private final ItemRepository itemRepository;
    private final SubItemTypeRepository subItemTypeRepository;
    private final CustomerRepository customerRepository;

    @Transactional(readOnly = true)
    public Set<CartItem> findByCustomerId(Long customerId) {
        return customerRepository.findById(customerId)
                .map(Customer::getCartItems)
                .orElse(Set.of());
    }

    @Transactional(readOnly = true)
    public List<CartItem> findByCustomerIdAndCanteenId(Long customerId, Long canteenId) {
        return cartItemRepository.findByCustomerIdAndItemCanteenId(customerId, canteenId);
    }

    public CartItem addToCart(final Customer customer, final CartItemRequest request) {
        int qtyToAdd = request.quantity() == null ? 1 : request.quantity();
        if (qtyToAdd <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Quantity must be positive");
        }

        Item item = itemRepository.findById(request.itemId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "No item found with id: " + request.itemId()));

        if (!Boolean.TRUE.equals(item.getIsAvailable())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Item is currently unavailable");
        }

        if (item.getCanteen() != null
                && cartItemRepository.existsByCustomerIdAndItemCanteenIdNot(
                        customer.getId(), item.getCanteen().getId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cart already contains items from another canteen. Clear the cart before switching canteens.");
        }

        SubItemType subItemType = null;
        if (request.subItemTypeId() != null) {
            subItemType = subItemTypeRepository.findById(request.subItemTypeId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "No sub-item found with id: " + request.subItemTypeId()));

            if (!subItemType.getItem().getId().equals(item.getId())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Sub-item does not belong to the selected item");
            }
        }

        Optional<CartItem> existing = cartItemRepository.findCartItem(
                customer.getId(), item.getId(), request.subItemTypeId());

        if (existing.isPresent()) {
            CartItem cartItem = existing.get();
            cartItem.incrementQuantity(qtyToAdd);
            return cartItemRepository.save(cartItem);
        }

        CartItem cartItem = new CartItem();
        cartItem.setCustomer(customer);
        cartItem.setItem(item);
        cartItem.setSubItemType(subItemType);
        cartItem.setQuantity(qtyToAdd);
        return cartItemRepository.save(cartItem);
    }

    public Integer removeCartItem(Customer customer, Long id) {
        CartItem cartItem = cartItemRepository.findByIdAndCustomerId(id, customer.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No cart item found"));

        if (cartItem.getQuantity() == null || cartItem.getQuantity() <= 1) {
            cartItemRepository.delete(cartItem);
            return 0;
        }

        cartItem.decrementQuantity();
        return cartItemRepository.save(cartItem).getQuantity();
    }
}
