package com.example.notification.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.bind.annotation.*;

import com.example.notification.dto.NotificationRequest;
import com.example.notification.dto.NotificationResponseDto;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/notifications")
public class NotificationController {

    private static final String TOPIC = "notification-topic";

    @Autowired
    private KafkaTemplate<String, NotificationRequest> kafkaTemplate;

    @PostMapping("/send")
    public ResponseEntity<NotificationResponseDto> sendNotification(@Valid @RequestBody NotificationRequest request) {
        kafkaTemplate.send(TOPIC, request);
        return ResponseEntity.ok(new NotificationResponseDto(true, "📤 Notification sent via Kafka!"));
    }

}
