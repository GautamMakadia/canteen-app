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

import com.botmg3002.canteen.model.Category;
import com.botmg3002.canteen.model.User;
import com.botmg3002.canteen.schema.category.CategoryRequest;
import com.botmg3002.canteen.schema.category.CategoryResponse;
import com.botmg3002.canteen.security.AccessGuard;
import com.botmg3002.canteen.service.CategoryService;

@RequiredArgsConstructor
@RestController
@RequestMapping("/category")
public class CategoryController {

    private final CategoryService categoryService;
    private final AccessGuard accessGuard;

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<CategoryResponse> create(
            Authentication authentication,
            @Valid @RequestBody CategoryRequest categoryRequest) {
        accessGuard.assertAdminOwnsCanteen((User) authentication.getPrincipal(), categoryRequest.canteenId());
        Category category = categoryService.save(categoryRequest.toEntity());
        return ResponseEntity.created(URI.create("/category/" + category.getId()))
                .body(CategoryResponse.from(category));
    }

    @GetMapping("/{id}")
    public ResponseEntity<CategoryResponse> findById(@PathVariable Long id) {
        return categoryService.findById(id)
                .map(category -> ResponseEntity.ok(CategoryResponse.from(category)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/canteen/{canteenId}")
    public ResponseEntity<List<CategoryResponse>> findAllByCanteenId(@PathVariable Long canteenId) {
        return ResponseEntity.ok(
                categoryService.findAllByCanteenId(canteenId).stream()
                        .map(CategoryResponse::from)
                        .toList());
    }
}
