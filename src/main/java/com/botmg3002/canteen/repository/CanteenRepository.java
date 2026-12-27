package com.botmg3002.canteen.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.botmg3002.canteen.model.Canteen;

public interface CanteenRepository extends JpaRepository<Canteen, Long> {

    @EntityGraph(attributePaths = {"items", "items.subItemTypes"})
    Optional<Canteen> findWithItemsById(Long id);

    @EntityGraph(attributePaths = "categories")
    Optional<Canteen> findWithCategoriesById(Long id);
}
