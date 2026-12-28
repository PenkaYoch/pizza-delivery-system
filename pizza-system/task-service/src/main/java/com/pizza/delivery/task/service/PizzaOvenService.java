package com.pizza.delivery.task.service;

import com.pizza.delivery.task.dto.BakeRequested;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Service
public class PizzaOvenService {
    private final TaskService tasks;

    public PizzaOvenService(TaskService tasks) {
        this.tasks = tasks;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void bakePizza(BakeRequested request) {
        try {
            // 1. Simulate the baking duration (15 seconds)
            Thread.sleep(15_000);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return;
        }

        tasks.completeBaking(request.taskId());
    }

//    private void publishStatusChanged(Long taskId, PizzaOrderStatusChangedEvent event) {
//        try {
//            kafkaTemplate.send("pizza-orders", String.valueOf(taskId), event)
//                    .exceptionally(ex -> {
//                        log.warn("Failed to publish pizza task status event for task {}", taskId, ex);
//                        return null;
//                    });
//        } catch (RuntimeException ex) {
//            log.warn("Failed to publish pizza task status event for task {}", taskId, ex);
//        }
//    }
}
