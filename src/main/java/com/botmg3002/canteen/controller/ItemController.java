package com.botmg3002.canteen.controller;

import java.net.URI;
import java.util.List;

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

import com.botmg3002.canteen.model.Item;
import com.botmg3002.canteen.model.User;
import com.botmg3002.canteen.schema.item.ItemRequest;
import com.botmg3002.canteen.schema.item.ItemResponse;
import com.botmg3002.canteen.security.AccessGuard;
import com.botmg3002.canteen.service.ItemService;

@RequiredArgsConstructor
@RestController
@RequestMapping("/item")
public class ItemController {

    private final ItemService itemService;
    private final AccessGuard accessGuard;

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<ItemResponse> create(
            @Valid @RequestBody ItemRequest itemRequest,
            Authentication authentication) {
        accessGuard.assertAdminOwnsCanteen((User) authentication.getPrincipal(), itemRequest.canteenId());
        Item item = itemService.save(itemRequest.toEntity());
        return ResponseEntity.created(URI.create("/item/" + item.getId()))
                .body(ItemResponse.from(item));
    }

    @GetMapping
    public ResponseEntity<List<ItemResponse>> findAll() {
        return ResponseEntity.ok(
                itemService.findAll().stream()
                        .map(ItemResponse::from)
                        .toList());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ItemResponse> findById(@PathVariable Long id) {
        return itemService.findById(id)
                .map(item -> ResponseEntity.ok(ItemResponse.from(item)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
