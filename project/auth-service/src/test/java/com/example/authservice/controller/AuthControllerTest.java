package com.example.authservice.controller;

import com.example.authservice.dto.*;
import com.example.authservice.model.Role;
import com.example.authservice.model.User;
import com.example.authservice.service.AddressService;
import com.example.authservice.service.AuthService;
import com.example.authservice.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.springframework.http.ResponseEntity;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Collections;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
public class AuthControllerTest {

    @Mock
    private AuthService authService;

    @Mock
    private UserRepository userRepository;

    @Mock
    private AddressService addressService;

    @InjectMocks
    private AuthController authController;

    @Test
    public void testRegisterSuccess() {
        RegisterRequest request = new RegisterRequest("testuser", "password", Role.USER, "test@example.com");
        when(userRepository.existsByUsername("testuser")).thenReturn(false);
        when(userRepository.existsByEmail("test@example.com")).thenReturn(false);

        String otp = "123456";
        when(authService.generateOtp()).thenReturn(otp);

        ResponseEntity<String> response = authController.register(request);
        assertEquals(200, response.getStatusCodeValue());
        assertTrue(response.getBody().contains("OTP"));
    }

    @Test
    public void testVerifyOtpSuccess() {
        OtpVerificationRequest request = new OtpVerificationRequest("test@example.com", "123456");
        when(authService.verifyOtp("test@example.com", "123456")).thenReturn(true);

        ResponseEntity<String> response = authController.verifyOtp(request);
        assertEquals(200, response.getStatusCodeValue());
        assertEquals("User registered successfully", response.getBody());
    }

    @Test
    public void testLoginSuccess() {
        LoginRequest request = new LoginRequest("testuser", "password");
        AuthResponse authResponse = new AuthResponse("token");
        when(authService.login(request)).thenReturn(authResponse);

        ResponseEntity<AuthResponse> response = authController.login(request);
        assertEquals(200, response.getStatusCodeValue());
        assertEquals("token", response.getBody().getToken());
    }

    @Test
    public void testGetUser() {
        User user = User.builder().id(1L).username("testuser").email("test@example.com").role(Role.USER).build();
        when(authService.getUser("testuser")).thenReturn(user);

        ResponseEntity<UserResponse> response = authController.getUser("testuser");
        assertEquals(200, response.getStatusCodeValue());
        assertEquals("testuser", response.getBody().getUsername());
    }

    @Test
    public void testAddAddress() {
        AddressRequest request = new AddressRequest("Street", "City", "State", "12345", "Country");
        doNothing().when(addressService).addAddress(request, "testuser");

        ResponseEntity<String> response = authController.addAddress(request, "testuser");
        assertEquals(200, response.getStatusCodeValue());
        assertEquals("Address added successfully", response.getBody());
    }

    @Test
    public void testGetAddresses() {
        AddressResponse address = AddressResponse.builder().id(1L).street("Street").city("City").state("State").postalCode("12345").country("Country").build();
        when(addressService.getAddresses("testuser")).thenReturn(Collections.singletonList(address));

        ResponseEntity<List<AddressResponse>> response = authController.getAddresses("testuser");
        assertEquals(200, response.getStatusCodeValue());
        assertEquals(1, response.getBody().size());
    }
    

}
