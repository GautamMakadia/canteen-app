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
import com.botmg3002.canteen.model.Item;
import com.botmg3002.canteen.repository.CanteenRepository;
import com.botmg3002.canteen.repository.CategoryRepository;
import com.botmg3002.canteen.repository.ItemRepository;

@RequiredArgsConstructor
@Service
@Transactional(readOnly = true)
public class ItemService {

    private final ItemRepository itemRepository;
    private final CanteenRepository canteenRepository;
    private final CategoryRepository categoryRepository;

    public Optional<Item> findById(Long id) {
        return itemRepository.findById(id);
    }

    @Transactional
    public Item save(Item item) {
        if (item.getCanteen() == null || item.getCanteen().getId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "canteenId is required");
        }
        if (item.getCategory() == null || item.getCategory().getId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "categoryId is required");
        }

        Canteen canteen = canteenRepository.findById(item.getCanteen().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No canteen found"));
        Category category = categoryRepository.findById(item.getCategory().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No category found"));

        if (!category.getCanteen().getId().equals(canteen.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Category does not belong to the selected canteen");
        }

        item.setCanteen(canteen);
        item.setCategory(category);
        if (item.getIsAvailable() == null) {
            item.setIsAvailable(false);
        }
        if (item.getSubItemTypes() != null) {
            item.getSubItemTypes().forEach(subItem -> subItem.setItem(item));
        }

        return itemRepository.save(item);
    }

    public List<Item> findAll() {
        return itemRepository.findAll();
    }
}
