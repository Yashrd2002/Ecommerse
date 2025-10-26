package com.example.delivery.services;

import com.example.delivery.client.NotificationClient;
import com.example.delivery.client.OrderClient;
import com.example.delivery.client.UserClient;
import com.example.delivery.dto.AddressResponse;
import com.example.delivery.dto.DeliveryResponseDto;
import com.example.delivery.dto.NotificationRequest;
import com.example.delivery.dto.OrderDto;
import com.example.delivery.model.Delivery;
import com.example.delivery.model.DeliveryStatus;
import com.example.delivery.repository.DeliveryRepository;
import com.example.delivery.exceptions.APIException;
import com.example.delivery.exceptions.ResourceNotFoundException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class DeliveryService {

    @Autowired
    private DeliveryRepository deliveryRepository;

    @Autowired
    private OrderClient orderClient;

    @Autowired
    private UserClient addressClient;

    @Autowired
    private NotificationClient notificationClient;
    // Create delivery from order (seller)
    public DeliveryResponseDto createDeliveryFromOrder(Long sellerId, Long orderId, String courierName) {
        OrderDto order = orderClient.getOrderByIdForSeller(sellerId, orderId);
        if (order == null) throw new ResourceNotFoundException("Order", "orderId", orderId);

        AddressResponse address = addressClient.getAddressesById(order.getAddress().getId());
        if (address == null) throw new ResourceNotFoundException("Address", "addressId", order.getAddress().getId());

        Delivery delivery = new Delivery();
        delivery.setOrderId(order.getId());
        delivery.setUserId(order.getUserId());
        delivery.setAddressId(address.getId());
        delivery.setCourierName(courierName);
        delivery.setDeliveryStatus(DeliveryStatus.PENDING);
        delivery.setEstimatedDeliveryDate(LocalDate.now().plusDays(5));

        Delivery saved = deliveryRepository.save(delivery);

        return mapToDto(saved, address);
    }

    // Admin - get all deliveries
    public List<DeliveryResponseDto> getAllDeliveries() {
        return deliveryRepository.findAll().stream()
                .map(delivery -> {
                    AddressResponse address = addressClient.getAddressesById(delivery.getAddressId());
                    return mapToDto(delivery, address);
                })
                .collect(Collectors.toList());
    }

    // Admin - get delivery by ID
    public DeliveryResponseDto getDeliveryById(Long deliveryId) {
        Delivery delivery = deliveryRepository.findById(deliveryId)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery", "id", deliveryId));
        AddressResponse address = addressClient.getAddressesById(delivery.getAddressId());
        return mapToDto(delivery, address);
    }

    // User - get delivery by userId
    public DeliveryResponseDto getDeliveryByUser(Long userId, Long deliveryId) {
        Delivery delivery = deliveryRepository.findById(deliveryId)
                .filter(d -> d.getUserId().equals(userId))
                .orElseThrow(() -> new ResourceNotFoundException("Delivery", "id", deliveryId));
        AddressResponse address = addressClient.getAddressesById(delivery.getAddressId());
        return mapToDto(delivery, address);
    }

    public DeliveryResponseDto updateDeliveryStatus(Long sellerId, Long deliveryId, DeliveryStatus status) {
        // 1️⃣ Find delivery
        Delivery delivery = deliveryRepository.findById(deliveryId)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery", "id", deliveryId));

        // 2️⃣ Verify that the delivery belongs to a product of this seller
        OrderDto order = orderClient.getOrderByIdForSeller(sellerId, delivery.getOrderId());
        if (order == null) {
            throw new APIException("You are not authorized to update this delivery");
        }

        // 3️⃣ Update status
        delivery.setDeliveryStatus(status);
        if (status == DeliveryStatus.DELIVERED) {
            delivery.setActualDeliveryDate(LocalDate.now());

            // 4️⃣ Send delivery confirmation email
            
            try {
                NotificationRequest notification = new NotificationRequest();
                notification.setEmail(addressClient.getUser(order.getUserId()).getBody().getEmail()); // Ensure OrderDto has user email
                notification.setSubject("Your Order #" + delivery.getOrderId() + " Has Been Delivered!");
                notification.setMessage(
                    "Hello " + addressClient.getUser(order.getUserId()).getBody().getUsername()+ ",\n\n" +
                    "We are happy to inform you that your order #" + delivery.getOrderId() + " has been successfully delivered.\n" +
                    "We hope you enjoy your purchase!\n\n" +
                    "Thank you for shopping with E-Commerce Hub.\n\n" +
                    "Warm regards,\nE-Commerce Hub Team"
                );
                notificationClient.sendNotification(notification); // Feign call to Notification Service
            } catch (Exception e) {
                System.err.println("Failed to send delivery notification: " + e.getMessage());
            }
        }

        Delivery updatedDelivery = deliveryRepository.save(delivery);

        // 5️⃣ Get address for response
        AddressResponse address = addressClient.getAddressesById(delivery.getAddressId());

        return mapToDto(updatedDelivery, address);
    }


    // Utility mapping method
    private DeliveryResponseDto mapToDto(Delivery delivery, AddressResponse address) {
        DeliveryResponseDto dto = new DeliveryResponseDto();
        dto.setId(delivery.getId());
        dto.setOrderId(delivery.getOrderId());
        dto.setUserId(delivery.getUserId());
        dto.setCourierName(delivery.getCourierName());
        dto.setDeliveryStatus(delivery.getDeliveryStatus().name());
        dto.setEstimatedDeliveryDate(delivery.getEstimatedDeliveryDate());
        dto.setActualDeliveryDate(delivery.getActualDeliveryDate());
        dto.setAddress(address);
        return dto;
    }
    
    
}
