package com.botmg3002.canteen.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderStatusTest {

    @Test
    void createdAllowsOnlyPreparingOrCanceled() {
        assertTrue(OrderStatus.CREATED.canTransitionTo(OrderStatus.PREPARING));
        assertTrue(OrderStatus.CREATED.canTransitionTo(OrderStatus.CANCELED));
        assertFalse(OrderStatus.CREATED.canTransitionTo(OrderStatus.READY));
        assertFalse(OrderStatus.CREATED.canTransitionTo(OrderStatus.COMPLETED));
        assertFalse(OrderStatus.CREATED.canTransitionTo(OrderStatus.CREATED));
        assertFalse(OrderStatus.CREATED.canTransitionTo(null));
    }

    @Test
    void preparingAllowsOnlyReadyOrCanceled() {
        assertTrue(OrderStatus.PREPARING.canTransitionTo(OrderStatus.READY));
        assertTrue(OrderStatus.PREPARING.canTransitionTo(OrderStatus.CANCELED));
        assertFalse(OrderStatus.PREPARING.canTransitionTo(OrderStatus.CREATED));
        assertFalse(OrderStatus.PREPARING.canTransitionTo(OrderStatus.PREPARING));
        assertFalse(OrderStatus.PREPARING.canTransitionTo(OrderStatus.COMPLETED));
    }

    @Test
    void readyAllowsOnlyCompleted() {
        assertTrue(OrderStatus.READY.canTransitionTo(OrderStatus.COMPLETED));
        assertFalse(OrderStatus.READY.canTransitionTo(OrderStatus.CREATED));
        assertFalse(OrderStatus.READY.canTransitionTo(OrderStatus.PREPARING));
        assertFalse(OrderStatus.READY.canTransitionTo(OrderStatus.READY));
        assertFalse(OrderStatus.READY.canTransitionTo(OrderStatus.CANCELED));
    }

    @Test
    void terminalStatesRejectAllTransitions() {
        for (OrderStatus target : OrderStatus.values()) {
            assertFalse(OrderStatus.COMPLETED.canTransitionTo(target));
            assertFalse(OrderStatus.CANCELED.canTransitionTo(target));
        }
    }

    @Test
    void onlyCreatedAllowsCustomerCancellation() {
        assertTrue(OrderStatus.CREATED.canCustomerCancel());
        assertFalse(OrderStatus.PREPARING.canCustomerCancel());
        assertFalse(OrderStatus.READY.canCustomerCancel());
        assertFalse(OrderStatus.COMPLETED.canCustomerCancel());
        assertFalse(OrderStatus.CANCELED.canCustomerCancel());
    }
}
