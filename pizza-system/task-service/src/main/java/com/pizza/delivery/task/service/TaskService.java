package com.pizza.delivery.task.service;

import com.pizza.delivery.task.controller.TaskController;
import com.pizza.delivery.task.dto.BakeRequested;
import com.pizza.delivery.task.model.PizzaTask;
import com.pizza.delivery.task.model.PizzaTaskStatus;
import com.pizza.delivery.task.outbox.OutboxService;
import com.pizza.delivery.task.repository.TaskRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class TaskService {
    private static final Logger log = LoggerFactory.getLogger(TaskService.class);
    private final TaskRepository repository;;
    private final ApplicationEventPublisher events;
    private final OutboxService outboxService;
    private final EntityManager entityManager;


    public TaskService(TaskRepository repository, ApplicationEventPublisher events, EntityManager entityManager, PizzaOvenService ovenService, OutboxService outboxService) {
        this.repository = repository;
        this.entityManager = entityManager;
        this.events = events;
        this.outboxService = outboxService;
    }

    @Transactional
    public PizzaTask createPizzaTask(TaskController.OrderRequest request) {
        // 1. Save initial entity as Preparing
        PizzaTask task = new PizzaTask();
        task.setPizzaName(request.name());
        task.setStatus(PizzaTaskStatus.PREPARING);
        PizzaTask savedTask = repository.saveAndFlush(task);

        // 2. Save the event in the same transaction (in outbox table)
        outboxService.enqueue(savedTask.getId(), savedTask.getPizzaName(), savedTask.getStatus().name());

        // 3. Request baking after successful transaction commit
        events.publishEvent(new BakeRequested(savedTask.getId()));

        // 4. Return the entity instantly so the controller doesn't block
        return savedTask;

    }

    @Transactional(readOnly = true)
    public List<PizzaTask> getTasks() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public Optional<PizzaTask> getTask(Long id) {
        return repository.findById(id);
    }

    @Transactional
    public boolean deleteTask(Long id) {
        PizzaTask task = lockTask(id);
        if(task == null) {
            return false;
        }

        enqueue(task, PizzaTaskStatus.DELETED);
        repository.deleteById(id);
        return true;

//        return repository.findById(id).map(task -> {
//            publishStatusChanged(task.getId(), new PizzaOrderStatusChangedEvent(task.getId(), task.getPizzaName(), PizzaTaskStatus.DELETED.name()));
//            repository.deleteById(id);
//            return true;
//        }).orElse(false);
    }

    @Transactional
    public Optional<PizzaTask> updateTask(Long id, TaskController.UpdateTaskRequest updateTaskRequest) {
        PizzaTask task = lockTask(id);
        if(task == null) {
            return Optional.empty();
        }

        String pizzaName = updateTaskRequest.pizzaName();
        if(pizzaName != null && !pizzaName.isBlank() && !pizzaName.trim().equals(task.getPizzaName())) {
            task.setPizzaName(pizzaName.trim());
            enqueue(task, PizzaTaskStatus.UPDATED);
        }

        return Optional.of(task);
//        return repository.findById(id).map(task -> {
//
//            if (updateTaskRequest.pizzaName() != null && !updateTaskRequest.pizzaName().isBlank() && !updateTaskRequest.pizzaName().equals(task.getPizzaName())
//            ) {
//                task.setPizzaName(updateTaskRequest.pizzaName().trim());
//                publishStatusChanged(task.getId(), new PizzaOrderStatusChangedEvent(task.getId(), task.getPizzaName(), PizzaTaskStatus.UPDATED.name()));
//                return repository.saveAndFlush(task);
//            }
//
//            return task;
//        });
    }

    private PizzaTask lockTask(Long id) {
     return entityManager.find(PizzaTask.class, id, LockModeType.PESSIMISTIC_WRITE);
    }

//    private void publishStatusChanged(Long taskId, PizzaOrderStatusChangedEvent event) {
//        try {
//            kafkaTemplate.send("pizza-orders", String.valueOf(taskId), event).exceptionally(ex -> {
//                log.warn("Failed to publish pizza task status event for task {}", taskId, ex);
//                return null;
//            });
//        } catch (RuntimeException ex) {
//            log.warn("Failed to publish pizza task status event for task {}", taskId, ex);
//        }
//    }

    private void enqueue(PizzaTask task, PizzaTaskStatus status) {
        outboxService.enqueue(task.getId(), task.getPizzaName(), status.name());
    }

    @Transactional
    public void completeBaking(Long id) {
        PizzaTask task = lockTask(id);
        if(task == null || task.getStatus() != PizzaTaskStatus.PREPARING) {
            return;
        }

        task.setStatus(PizzaTaskStatus.READY);
        outboxService.enqueue(task.getId(), task.getPizzaName(), PizzaTaskStatus.READY.name());
    }
}
