package com.botmg3002.canteen.model;

public enum OrderStatus {
    CREATED, PREPARING, READY, COMPLETED, CANCELED;

    public boolean canTransitionTo(OrderStatus target) {
        if (target == null) {
            return false;
        }
        return switch (this) {
            case CREATED -> target == PREPARING || target == CANCELED;
            case PREPARING -> target == READY || target == CANCELED;
            case READY -> target == COMPLETED;
            case COMPLETED, CANCELED -> false;
        };
    }

    public boolean canCustomerCancel() {
        return this == CREATED;
    }
}
