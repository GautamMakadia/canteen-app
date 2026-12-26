package com.botmg3002.canteen.service;

import java.util.List;
import java.util.Optional;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.botmg3002.canteen.model.Canteen;
import com.botmg3002.canteen.model.Category;
import com.botmg3002.canteen.repository.CanteenRepository;
import com.botmg3002.canteen.repository.CategoryRepository;

@RequiredArgsConstructor
@Service
@Transactional(readOnly = true)
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final CanteenRepository canteenRepository;

    @Transactional
    public Category save(Category category) {
        if (category.getCanteen() == null || category.getCanteen().getId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "canteenId is required");
        }
        Canteen canteen = canteenRepository.findById(category.getCanteen().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No canteen found"));
        category.setCanteen(canteen);
        return categoryRepository.save(category);
    }

    public Optional<Category> findById(Long id) {
        return categoryRepository.findById(id);
    }

    public List<Category> findAllByCanteenId(Long canteenId) {
        return categoryRepository.findAllByCanteenId(canteenId);
    }
}
