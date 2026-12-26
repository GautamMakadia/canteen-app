package com.botmg3002.canteen.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.botmg3002.canteen.model.SubItemType;

public interface SubItemTypeRepository extends JpaRepository<SubItemType, Long> {
    List<SubItemType> findByItemId(Long id);
}
