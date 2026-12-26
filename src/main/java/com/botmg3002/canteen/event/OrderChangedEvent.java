package com.botmg3002.canteen.event;

import com.botmg3002.canteen.schema.order.OrderResponse;

public record OrderChangedEvent(OrderResponse order) {
}
