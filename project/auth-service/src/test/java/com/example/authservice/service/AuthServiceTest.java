package com.example.authservice.service;

import com.example.authservice.dto.AuthResponse;
import com.example.authservice.dto.LoginRequest;
import com.example.authservice.dto.RegisterRequest;
import com.example.authservice.exceptions.APIException;
import com.example.authservice.exceptions.ResourceNotFoundException;
import com.example.authservice.model.OtpVerification;
import com.example.authservice.model.Role;
import com.example.authservice.model.User;
import com.example.authservice.repository.OtpRepository;
import com.example.authservice.repository.UserRepository;
import com.example.authservice.security.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class AuthServiceTest {

	@Mock
	private UserRepository userRepository;

	@Mock
	private PasswordEncoder passwordEncoder;

	@Mock
	private JwtUtil jwtUtil;

	@Mock
	private JavaMailSender mailSender;

	@Mock
	private OtpRepository otpRepository;

	private AuthService authService;

	@BeforeEach
	public void setUp() {
	    MockitoAnnotations.openMocks(this);
	    authService = new AuthService(userRepository, passwordEncoder, jwtUtil);
	    ReflectionTestUtils.setField(authService, "otpRepository", otpRepository);
	    ReflectionTestUtils.setField(authService, "mailSender", mailSender);
	}

    @Test
    public void testSendOtpEmail() {
        String email = "test@example.com";
        String otp = "123456";

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        doNothing().when(mailSender).send(any(SimpleMailMessage.class));

        authService.sendOtpEmail(email, otp);

        verify(mailSender, times(1)).send(captor.capture());
        SimpleMailMessage sentMessage = captor.getValue();

        assertEquals(email, sentMessage.getTo()[0]);
        assertTrue(sentMessage.getText().contains(otp));
        assertTrue(sentMessage.getSubject().contains("Verify Your Email"));
    }

    @Test
    public void testStoreOtpAndUser() {
        RegisterRequest request = new RegisterRequest("testuser", "password", Role.USER, "test@example.com");
        authService.storeOtpAndUser(request, "123456");
        verify(otpRepository, times(1)).save(any(OtpVerification.class));
    }

    @Test
    public void testVerifyOtpSuccess() {
        String email = "test@example.com";
        String otp = "123456";
        OtpVerification record = OtpVerification.builder()
            .email(email)
            .username("testuser")
            .password("password")
            .role("USER")
            .otp(otp)
            .expiryTime(LocalDateTime.now().plusMinutes(5))
            .build();

        when(otpRepository.findTopByEmailOrderByExpiryTimeDesc(email)).thenReturn(Optional.of(record));
        when(passwordEncoder.encode("password")).thenReturn("encodedPassword");
        when(userRepository.save(any(User.class))).thenReturn(new User());

        boolean result = authService.verifyOtp(email, otp);

        assertTrue(result);
        verify(userRepository).save(any(User.class));
        verify(otpRepository).delete(record);
    }

    @Test
    public void testVerifyOtpInvalid() {
        String email = "test@example.com";
        String correctOtp = "123456";
        String wrongOtp = "wrongOtp";

        OtpVerification record = OtpVerification.builder()
            .email(email)
            .username("testuser")
            .password("password")
            .role("USER")
            .otp(correctOtp)
            .expiryTime(LocalDateTime.now().plusMinutes(5))
            .build();

        when(otpRepository.findTopByEmailOrderByExpiryTimeDesc(email)).thenReturn(Optional.of(record));

        boolean result = authService.verifyOtp(email, wrongOtp);
        assertFalse(result);

        ArgumentCaptor<OtpVerification> captor = ArgumentCaptor.forClass(OtpVerification.class);
        verify(otpRepository).delete(captor.capture());
        assertEquals(email, captor.getValue().getEmail());
    }

    @Test
    public void testVerifyOtpExpired() {
        String email = "test@example.com";
        String otp = "123456";
        OtpVerification record = OtpVerification.builder()
            .email(email)
            .username("testuser")
            .password("password")
            .role("USER")
            .otp(otp)
            .expiryTime(LocalDateTime.now().minusMinutes(1))
            .build();

        when(otpRepository.findTopByEmailOrderByExpiryTimeDesc(email)).thenReturn(Optional.of(record));

        boolean result = authService.verifyOtp(email, otp);
        assertFalse(result);
        verify(otpRepository).delete(record);
    }

    @Test
    public void testVerifyOtpNotFound() {
        String email = "notfound@example.com";
        String otp = "123456";

        when(otpRepository.findTopByEmailOrderByExpiryTimeDesc(email)).thenReturn(Optional.empty());

        APIException exception = assertThrows(APIException.class, () -> authService.verifyOtp(email, otp));
        assertTrue(exception.getMessage().contains("OTP record not found"));
    }

    @Test
    public void testLoginSuccess() {
        LoginRequest request = new LoginRequest("testuser", "password");
        User user = User.builder()
            .username("testuser")
            .password("encoded")
            .role(Role.USER)
            .email("test@example.com")
            .build();

        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password", "encoded")).thenReturn(true);
        when(jwtUtil.generateToken("testuser", "USER")).thenReturn("token");

        AuthResponse response = authService.login(request);
        assertEquals("token", response.getToken());
    }

    @Test
    public void testLoginInvalidPassword() {
        LoginRequest request = new LoginRequest("testuser", "wrong");
        User user = User.builder()
            .username("testuser")
            .password("encoded")
            .role(Role.USER)
            .email("test@example.com")
            .build();

        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "encoded")).thenReturn(false);

        assertThrows(APIException.class, () -> authService.login(request));
    }

    @Test
    public void testGetUserSuccess() {
        String username = "testuser";
        User user = User.builder()
            .username(username)
            .password("encoded")
            .role(Role.USER)
            .email("test@example.com")
            .build();

        when(userRepository.findByUsername(username)).thenReturn(Optional.of(user));
        User result = authService.getUser(username);
        assertEquals(username, result.getUsername());
    }

    @Test
    public void testGetUserNotFound() {
        String username = "unknown";
        when(userRepository.findByUsername(username)).thenThrow(new ResourceNotFoundException("User", "username", username));
        assertThrows(ResourceNotFoundException.class, () -> authService.getUser(username));
    }
}