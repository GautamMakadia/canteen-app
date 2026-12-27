package com.botmg3002.canteen.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.botmg3002.canteen.model.Item;

public interface ItemRepository extends JpaRepository<Item, Long> {

    @Override
    @EntityGraph(attributePaths = "subItemTypes")
    List<Item> findAll();

    @Override
    @EntityGraph(attributePaths = "subItemTypes")
    Optional<Item> findById(Long id);
}
