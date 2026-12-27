package com.pizza.delivery.task.outbox;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OutboxService {
    private final OutboxEventRepository repository;

    public OutboxService(OutboxEventRepository repository) {
        this.repository = repository;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void enqueue(Long taskId, String pizzaName, String status) {
        OutboxEvent event = new OutboxEvent(taskId, pizzaName, status);
        repository.save(event);
    }
}
