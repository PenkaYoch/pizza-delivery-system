package com.pizza.delivery.task.outbox;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "outbox_event")
public class OutboxEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private UUID eventId;

    @Column(nullable = false)
    private Long taskId;

    @Column(nullable = false)
    private String pizzaName;

    @Column(nullable = false)
    private String status;

    @Column(nullable = false)
    private Instant createdAt;

    private Instant publishedAt;

    public OutboxEvent(Long taskId, String pizzaName, String status) {
        this.eventId = UUID.randomUUID();
        this.taskId = taskId;
        this.pizzaName = pizzaName;
        this.createdAt = Instant.now();
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public String getStatus() {
        return status;
    }

    public String getPizzaName() {
        return pizzaName;
    }

    public Long getTaskId() {
        return taskId;
    }

    public UUID getEventId() {
        return eventId;
    }

    public Long getId() {
        return id;
    }

    public void markPublished() {
        this.publishedAt = Instant.now();
    }
}
