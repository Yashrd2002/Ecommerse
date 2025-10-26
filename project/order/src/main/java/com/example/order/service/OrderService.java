package com.example.order.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.example.order.client.CartClient;
import com.example.order.client.InventoryClient;
import com.example.order.client.NotificationClient;
import com.example.order.client.UserClient;
import com.example.order.client.WalletClient;
import com.example.order.exceptions.APIException;
import com.example.order.exceptions.ResourceNotFoundException;
import com.example.order.model.Order;
import com.example.order.model.OrderItem;
import com.example.order.payload.*;
import com.example.order.repository.OrderRepository;

import jakarta.transaction.Transactional;

@Service
public class OrderService {

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private CartClient cartClient;

    @Autowired
    private UserClient userClient;

    @Autowired
    private WalletClient walletClient;

    @Autowired
    private InventoryClient inventoryClient;

    @Autowired
    private NotificationClient notificationClient;
    
    // 🟢 Place Order
    @Transactional
    public OrderDto placeOrder(Long userId) {
        // 1️⃣ Get user details

        if (userId == null) {
            throw new APIException("User not found: " + userId);
        }

        // 2️⃣ Get address list
        ResponseEntity<List<AddressResponse>> addressResponse = userClient.getAddresses(userId);
        List<AddressResponse> addresses = addressResponse.getBody();
        if (addresses == null || addresses.isEmpty()) {
            throw new APIException("No address found for user: " + userId);
        }
        AddressResponse address = addresses.get(0);

        // 3️⃣ Get cart
        CartResponse cart = cartClient.getCart(userId);
        if (cart == null || cart.getItems() == null || cart.getItems().isEmpty()) {
            throw new APIException("Cart is empty. Cannot place order.");
        }

        // 4️⃣ Check stock
        for (CartItemResponse cartItem : cart.getItems()) {
            InventoryDto stock = inventoryClient.checkStock(cartItem.getProductId());
            if (stock == null || stock.getQuantityAvailable() < cartItem.getQuantity()) {
                throw new APIException("Insufficient stock for product: " + cartItem.getProductName());
            }
        }

        // 5️⃣ Create order
        Order order = new Order();
        order.setUserId(userId);
        order.setOrderDate(LocalDate.now());
        order.setOrderStatus("PLACED");
        order.setAddressId(address.getId());

        double totalAmount = 0.0;
        List<OrderItem> orderItems = new ArrayList<>();

        for (CartItemResponse cartItem : cart.getItems()) {
            OrderItem item = new OrderItem();
            item.setProductId(cartItem.getProductId());
            item.setProductName(cartItem.getProductName());
            item.setQuantity(cartItem.getQuantity());
            item.setPrice(cartItem.getPrice());
            item.setDiscount(cartItem.getSpecialPrice());
            item.setSellerId(cartItem.getSellerId());
            item.setOrder(order);
            totalAmount += cartItem.getQuantity() * cartItem.getSpecialPrice();
            orderItems.add(item);
        }

        order.setOrderItems(orderItems);
        order.setTotalAmount(totalAmount);

        // 6️⃣ Deduct money
        ResponseEntity<WalletResponse> walletResponse = walletClient.removeMoney(userId, totalAmount);
        if (walletResponse == null || walletResponse.getBody() == null || walletResponse.getBody().getBalance() < 0) {
            throw new APIException("Wallet deduction failed or insufficient balance.");
        }

        // 7️⃣ Save order
        Order savedOrder = orderRepository.save(order);

        // 8️⃣ Reduce stock
        for (CartItemResponse cartItem : cart.getItems()) {
            inventoryClient.reduceStock(cartItem.getProductId(), cartItem.getQuantity());
        }

        // 9️⃣ Clear cart
        cartClient.clearCart(userId);

     // 🔟 Send notification (Feign call)
        try {
            // Fetch user details
            String userEmail = userClient.getUser(userId).getBody().getEmail();
            String userName = userClient.getUser(userId).getBody().getUsername(); // Optional: if you store user name
            AddressResponse shippingAddress = addressResponse.getBody().get(0); // Already fetched earlier

            // Build email message
            StringBuilder orderItemsText = new StringBuilder();
            for (CartItemResponse item : cart.getItems()) {
                orderItemsText.append(String.format(
                    "• %s x %d – ₹%.2f\n",
                    item.getProductName(),
                    item.getQuantity(),
                    item.getSpecialPrice()
                ));
            }

            String emailBody = String.format(
                "Hi %s,\n\n" +
                "Thank you for shopping with E-Commerce Hub! 🎉\n\n" +
                "We are excited to confirm that your order has been successfully placed.\n\n" +
                "🛒 Order ID: %d\n" +
                "🏠 Shipping Address: %s, %s, %s, %s, %s\n\n" +
                "Order Details:\n%s\n" +
                "💰 Total Amount: ₹%.2f\n\n" +
                "You will receive another email once your order is shipped.\n\n" +
                "Warm regards,\n" +
                "E-Commerce Hub Team",
                userName != null ? userName : "Customer",
                savedOrder.getOrderId(),
                shippingAddress.getStreet(),
                shippingAddress.getCity(),
                shippingAddress.getState(),
                shippingAddress.getPostalCode(),
                shippingAddress.getCountry(),
                orderItemsText.toString(),
                savedOrder.getTotalAmount()
            );

            // Prepare notification request
            NotificationRequest notification = new NotificationRequest();
            notification.setEmail(userEmail);
            notification.setSubject("Order Confirmation #" + savedOrder.getOrderId());
            notification.setMessage(emailBody);

            // Send notification via Feign client
            notificationClient.sendNotification(notification);
        } catch (Exception e) {
            // Log the exception but don't fail the transaction
            System.err.println("Failed to send notification: " + e.getMessage());
        }

        
        return mapToDto(savedOrder, address);
    }

    // 🟢 Get user orders
    public List<OrderDto> getOrdersByUserId(Long userId) {
        if (userId == null) {
            throw new ResourceNotFoundException("User", "userId", userId);
        }

        List<Order> orders = orderRepository.findByUserId(userId);
        if (orders.isEmpty()) {
            throw new ResourceNotFoundException("Orders", "userId", userId);
        }

        List<OrderDto> dtos = new ArrayList<>();
        for (Order order : orders) {
        	List<AddressResponse> addressList = userClient.getAddresses(order.getAddressId()).getBody();
        	AddressResponse address = (addressList != null && !addressList.isEmpty()) ? addressList.get(0) : null;
            dtos.add(mapToDto(order, address));
        }

        return dtos;
    }

    // 🟢 Get seller orders
    public List<OrderDto> getOrdersBySellerId(Long sellerId) {
        List<Order> orders = orderRepository.findOrdersBySellerId(sellerId);
        if (orders.isEmpty()) {
            throw new ResourceNotFoundException("Orders", "sellerId", sellerId);
        }

        List<OrderDto> dtos = new ArrayList<>();
        for (Order order : orders) {
        	AddressResponse address = userClient.getAddressesById(order.getAddressId()).getBody();

            dtos.add(mapToDto(order, address));
        }

        return dtos;
    }

    // 🟢 Get a single order by seller
    public OrderDto getOrderByIdForSeller(Long sellerId, Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "orderId", orderId));

        boolean isSellerOrder = order.getOrderItems().stream()
                .anyMatch(item -> item.getSellerId().equals(sellerId));

        if (!isSellerOrder) {
            throw new APIException("You are not authorized to view this order");
        }

        AddressResponse address = userClient.getAddressesById(order.getAddressId()).getBody();

        return mapToDto(order, address);
    }

    // 🧩 Utility: Convert Entity -> DTO
    private OrderDto mapToDto(Order order, AddressResponse address) {
        List<OrderItemDto> items = new ArrayList<>();
        for (OrderItem item : order.getOrderItems()) {
            items.add(new OrderItemDto(
                    item.getProductId(),
                    item.getProductName(),
                    item.getQuantity(),
                    item.getPrice(),
                    item.getDiscount(),
                    item.getSellerId()
            ));
        }

        return new OrderDto(
                order.getOrderId(),
                order.getUserId(),
                order.getOrderDate(),
                order.getOrderStatus(),
                order.getTotalAmount(),
                address,
                items
        );
    }
}
