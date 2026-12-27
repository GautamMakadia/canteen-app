package com.botmg3002.canteen.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.botmg3002.canteen.model.CanteenStaff;

public interface CanteenStaffRepository extends JpaRepository<CanteenStaff, Long> {
}
