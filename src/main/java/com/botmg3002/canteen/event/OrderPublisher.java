package com.botmg3002.canteen.event;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.botmg3002.canteen.schema.order.OrderResponse;

@Slf4j
@Component
public class OrderPublisher {

    private final Map<Long, List<SseEmitter>> canteenEmitters = new ConcurrentHashMap<>();
    private final Map<Long, List<SseEmitter>> customerEmitters = new ConcurrentHashMap<>();

    public SseEmitter subscribeCanteen(Long canteenId) {
        return register(canteenEmitters, canteenId);
    }

    public SseEmitter subscribeCustomer(Long customerId) {
        return register(customerEmitters, customerId);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderChanged(OrderChangedEvent event) {
        publish(event.order());
    }

    public void publish(OrderResponse order) {
        if (order == null) {
            return;
        }
        if (order.canteenId() != null) {
            dispatch(canteenEmitters, order.canteenId(), order);
        }
        if (order.customerId() != null) {
            dispatch(customerEmitters, order.customerId(), order);
        }
    }

    @Scheduled(fixedRate = 15_000)
    public void sendHeartbeats() {
        pingAll(canteenEmitters);
        pingAll(customerEmitters);
    }

    private SseEmitter register(Map<Long, List<SseEmitter>> registry, Long key) {
        SseEmitter emitter = new SseEmitter(0L);
        List<SseEmitter> emitters = registry.computeIfAbsent(key, ignored -> new CopyOnWriteArrayList<>());
        emitters.add(emitter);

        Runnable cleanup = () -> removeEmitter(registry, key, emitter);
        emitter.onCompletion(cleanup);
        emitter.onTimeout(cleanup);
        emitter.onError(ignored -> cleanup.run());
        return emitter;
    }

    private void dispatch(Map<Long, List<SseEmitter>> registry, Long key, OrderResponse payload) {
        List<SseEmitter> emitters = registry.get(key);
        if (emitters == null || emitters.isEmpty()) {
            return;
        }
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event().data(payload));
            } catch (IOException | IllegalStateException ex) {
                log.debug("Removing disconnected SSE emitter for key={}", key);
                removeEmitter(registry, key, emitter);
            }
        }
    }

    private void pingAll(Map<Long, List<SseEmitter>> registry) {
        registry.forEach((key, emitters) -> {
            for (SseEmitter emitter : emitters) {
                try {
                    emitter.send(SseEmitter.event().comment("ping"));
                } catch (IOException | IllegalStateException ex) {
                    removeEmitter(registry, key, emitter);
                }
            }
        });
    }

    private void removeEmitter(Map<Long, List<SseEmitter>> registry, Long key, SseEmitter emitter) {
        registry.computeIfPresent(key, (ignored, emitters) -> {
            emitters.remove(emitter);
            return emitters.isEmpty() ? null : emitters;
        });
    }
}
