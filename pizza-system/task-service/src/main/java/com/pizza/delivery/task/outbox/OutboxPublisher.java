package com.pizza.delivery.task.outbox;

import com.pizza.delivery.task.dto.PizzaOrderStatusChangedEvent;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutionException;

@ComponentScan
public class OutboxPublisher {

    private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);

    private final OutboxEventRepository repository;

    private final KafkaTemplate<String, PizzaOrderStatusChangedEvent> kafka;

    public OutboxPublisher(OutboxEventRepository repository, KafkaTemplate<String, PizzaOrderStatusChangedEvent> kafka) {
        this.repository = repository;
        this.kafka = kafka;
    }

    @Scheduled(fixedDelayString = "${app.outbox.poll-delay-ms:2000}")
    public void publishPending() {

        var events = repository.findTop50ByPublishedAtIsNullOrderByIdAsc();

        for(OutboxEvent event : events) {
            try {
                kafka.send(toRecord(event)).get();
                event.markPublished();
                repository.save(event);
            } catch(InterruptedException ex) {
                Thread.currentThread().interrupt();
                return;
            } catch(ExecutionException | RuntimeException ex) {
                log.warn("Failed to publish event {}", event.getEventId(), ex);
                return;
            }
        }
    }

    private ProducerRecord<String, PizzaOrderStatusChangedEvent> toRecord(OutboxEvent event) {

        var payload = new PizzaOrderStatusChangedEvent(event.getTaskId(), event.getPizzaName(), event.getStatus());
        var record = new ProducerRecord<>("pizza-orders", event.getTaskId().toString(), payload);
        record.headers().add("eventId", event.getEventId().toString().getBytes(StandardCharsets.UTF_8));
        return record;
    }


}
