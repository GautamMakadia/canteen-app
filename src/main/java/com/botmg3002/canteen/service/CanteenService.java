package com.botmg3002.canteen.service;

import java.util.List;
import java.util.Optional;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.botmg3002.canteen.model.Canteen;
import com.botmg3002.canteen.repository.CanteenRepository;

@RequiredArgsConstructor
@Service
@Transactional(readOnly = true)
public class CanteenService {

    private final CanteenRepository canteenRepository;

    public List<Canteen> findAll() {
        return canteenRepository.findAll();
    }

    public Optional<Canteen> findById(Long id) {
        return canteenRepository.findById(id);
    }

    public Optional<Canteen> findByIdWithItems(Long id) {
        return canteenRepository.findWithItemsById(id);
    }

    public Optional<Canteen> findByIdWithCategories(Long id) {
        return canteenRepository.findWithCategoriesById(id);
    }

    @Transactional()
    public Canteen save(Canteen canteen) {
        return canteenRepository.save(canteen);
    }
}
