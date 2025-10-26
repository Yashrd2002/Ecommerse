package com.example.notification.service;

import com.example.notification.dto.NotificationRequest;
import com.example.notification.model.Notification;
import com.example.notification.repository.NotificationRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {

    @Autowired
    private NotificationRepository repository;

    @Autowired
    private EmailService emailService;

    @KafkaListener(topics = "notification-topic", groupId = "notification-group")
    public void consume(NotificationRequest request) {
        System.out.println("📩 Received Kafka message: " + request);
        Notification notification = Notification.builder()
                .email(request.getEmail())
                .subject(request.getSubject())
                .message(request.getMessage())
                .build();
        repository.save(notification);
        emailService.sendEmail(request);
    }
}
