package com.botmg3002.canteen.service;

import java.util.Optional;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.botmg3002.canteen.model.Customer;
import com.botmg3002.canteen.repository.CustomerRepository;

@RequiredArgsConstructor
@Service
@Transactional(readOnly = true)
public class CustomerService {

    private final CustomerRepository customerRepository;

    public Optional<Customer> findByUserId(Long id) {
        return customerRepository.findByUserId(id);
    }
}
