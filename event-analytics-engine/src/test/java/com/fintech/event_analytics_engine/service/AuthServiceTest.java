package com.fintech.event_analytics_engine.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.fintech.event_analytics_engine.dto.AuthResponse;
import com.fintech.event_analytics_engine.dto.LoginRequest;
import com.fintech.event_analytics_engine.dto.RegisterRequest;
import com.fintech.event_analytics_engine.model.User;
import com.fintech.event_analytics_engine.repository.UserRepository;
import com.fintech.event_analytics_engine.security.JwtUtil;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private AuthenticationManager authenticationManager;

    @InjectMocks
    private AuthService authService;

    private User sampleUser;

    @BeforeEach
    void setUp() {
        sampleUser = new User("srinidhi", "srinidhi@example.com", "encoded_password", "ROLE_USER");
        sampleUser.setId(1L);
    }

    @Test
    void register_ShouldSaveUserAndReturnJwtToken() {
        RegisterRequest request = new RegisterRequest("srinidhi", "srinidhi@example.com", "password123");

        when(userRepository.existsByUsername("srinidhi")).thenReturn(false);
        when(userRepository.existsByEmail("srinidhi@example.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("encoded_password");
        when(userRepository.save(any(User.class))).thenReturn(sampleUser);
        when(jwtUtil.generateToken("srinidhi", "ROLE_USER")).thenReturn("mocked_jwt_token");

        AuthResponse response = authService.register(request);

        assertNotNull(response);
        assertEquals("mocked_jwt_token", response.getToken());
        assertEquals("srinidhi", response.getUsername());
        assertEquals("srinidhi@example.com", response.getEmail());
        verify(userRepository, times(1)).save(any(User.class));
    }

    @Test
    void register_WhenUsernameTaken_ShouldThrowIllegalArgumentException() {
        RegisterRequest request = new RegisterRequest("srinidhi", "srinidhi@example.com", "password123");

        when(userRepository.existsByUsername("srinidhi")).thenReturn(true);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> authService.register(request));
        assertTrue(ex.getMessage().contains("already taken"));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void register_WhenEmailTaken_ShouldThrowIllegalArgumentException() {
        RegisterRequest request = new RegisterRequest("srinidhi", "srinidhi@example.com", "password123");

        when(userRepository.existsByUsername("srinidhi")).thenReturn(false);
        when(userRepository.existsByEmail("srinidhi@example.com")).thenReturn(true);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> authService.register(request));
        assertTrue(ex.getMessage().contains("already registered"));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void login_WithValidCredentials_ShouldReturnJwtToken() {
        LoginRequest request = new LoginRequest("srinidhi", "password123");

        when(userRepository.findByUsername("srinidhi")).thenReturn(Optional.of(sampleUser));
        when(jwtUtil.generateToken("srinidhi", "ROLE_USER")).thenReturn("mocked_jwt_token");

        AuthResponse response = authService.login(request);

        assertNotNull(response);
        assertEquals("mocked_jwt_token", response.getToken());
        assertEquals("srinidhi", response.getUsername());
        verify(authenticationManager, times(1)).authenticate(any(UsernamePasswordAuthenticationToken.class));
    }
}
