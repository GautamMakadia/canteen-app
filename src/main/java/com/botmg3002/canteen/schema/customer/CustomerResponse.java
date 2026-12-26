package com.botmg3002.canteen.schema.customer;

import com.botmg3002.canteen.model.Customer;
import com.botmg3002.canteen.schema.user.UserResponse;

public record CustomerResponse(Long id, String name, Long phone, UserResponse user) {

    public static CustomerResponse from(Customer customer) {
        if (customer == null) {
            return null;
        }
        return new CustomerResponse(
                customer.getId(),
                customer.getName(),
                customer.getPhone(),
                UserResponse.from(customer.getUser()));
    }
}
