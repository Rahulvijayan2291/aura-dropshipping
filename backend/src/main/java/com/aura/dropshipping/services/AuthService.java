package com.aura.dropshipping.services;

import com.aura.dropshipping.dto.request.LoginRequest;
import com.aura.dropshipping.dto.request.RegisterRequest;
import com.aura.dropshipping.dto.response.AuthResponse;
import com.aura.dropshipping.exceptions.BadRequestException;
import com.aura.dropshipping.exceptions.ResourceNotFoundException;
import com.aura.dropshipping.exceptions.UnauthorizedException;
import com.aura.dropshipping.models.User;
import com.aura.dropshipping.repositories.UserRepository;
import com.aura.dropshipping.security.JwtService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {
    
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final EmailService emailService;
    
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        log.info("Registering new user with email: {}", request.getEmail());
        
        // Check if user exists
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new BadRequestException("Email already registered");
        }
        
        // Create new user
        User user = User.builder()
            .email(request.getEmail())
            .password(passwordEncoder.encode(request.getPassword()))
            .firstName(request.getFirstName())
            .lastName(request.getLastName())
            .phone(request.getPhone())
            .roles(List.of("ROLE_USER"))
            .status(User.AccountStatus.PENDING_VERIFICATION)
            .emailVerificationToken(generateVerificationToken())
            .emailVerified(false)
            .active(true)
            .failedLoginAttempts(0)
            .createdAt(LocalDateTime.now())
            .updatedAt(LocalDateTime.now())
            .build();
        
        user = userRepository.save(user);
        
        // Send verification email
        emailService.sendVerificationEmail(user.getEmail(), user.getEmailVerificationToken());
        
        // Generate JWT token
        String jwtToken = jwtService.generateToken(user);
        String refreshToken = jwtService.generateRefreshToken(user);
        
        log.info("User registered successfully: {}", user.getEmail());
        
        return AuthResponse.builder()
            .token(jwtToken)
            .refreshToken(refreshToken)
            .userId(user.getId())
            .email(user.getEmail())
            .firstName(user.getFirstName())
            .lastName(user.getLastName())
            .roles(user.getRoles())
            .build();
    }
    
    public AuthResponse login(LoginRequest request) {
        log.info("Login attempt for email: {}", request.getEmail());
        
        try {
            Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                    request.getEmail(),
                    request.getPassword()
                )
            );
            
            SecurityContextHolder.getContext().setAuthentication(authentication);
            
            User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
            
            // Check if email is verified
            if (!user.isEmailVerified()) {
                throw new UnauthorizedException("Please verify your email first");
            }
            
            // Check if account is locked
            if (user.getStatus() == User.AccountStatus.LOCKED) {
                throw new UnauthorizedException("Account is locked. Please contact support");
            }
            
            // Update last login
            user.setLastLoginAt(LocalDateTime.now());
            user.setFailedLoginAttempts(0);
            userRepository.save(user);
            
            String jwtToken = jwtService.generateToken(user);
            String refreshToken = jwtService.generateRefreshToken(user);
            
            log.info("User logged in successfully: {}", user.getEmail());
            
            return AuthResponse.builder()
                .token(jwtToken)
                .refreshToken(refreshToken)
                .userId(user.getId())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .roles(user.getRoles())
                .build();
                
        } catch (Exception e) {
            // Handle failed login
            userRepository.findByEmail(request.getEmail()).ifPresent(user -> {
                user.setFailedLoginAttempts(user.getFailedLoginAttempts() + 1);
                if (user.getFailedLoginAttempts() >= 5) {
                    user.setStatus(User.AccountStatus.LOCKED);
                }
                userRepository.save(user);
            });
            
            throw new UnauthorizedException("Invalid email or password");
        }
    }
    
    @CacheEvict(value = "users", key = "#userId")
    @Transactional
    public void logout(String userId) {
        log.info("Logging out user: {}", userId);
        SecurityContextHolder.clearContext();
    }
    
    @Cacheable(value = "users", key = "#email")
    public User getCurrentUser(String email) {
        return userRepository.findByEmail(email)
            .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
    
    @Transactional
    public void verifyEmail(String token) {
        log.info("Verifying email with token: {}", token);
        
        User user = userRepository.findByEmailVerificationToken(token)
            .orElseThrow(() -> new BadRequestException("Invalid verification token"));
        
        if (user.getEmailVerificationToken().equals(token)) {
            user.setEmailVerified(true);
            user.setStatus(User.AccountStatus.ACTIVE);
            user.setEmailVerificationToken(null);
            userRepository.save(user);
            log.info("Email verified successfully for user: {}", user.getEmail());
        } else {
            throw new BadRequestException("Invalid verification token");
        }
    }
    
    @Transactional
    public void forgotPassword(String email) {
        User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        
        String resetToken = UUID.randomUUID().toString();
        user.setResetToken(resetToken);
        user.setResetTokenExpiry(LocalDateTime.now().plusHours(24));
        userRepository.save(user);
        
        emailService.sendPasswordResetEmail(email, resetToken);
        log.info("Password reset email sent to: {}", email);
    }
    
    @Transactional
    public void resetPassword(String token, String newPassword) {
        User user = userRepository.findByResetToken(token)
            .orElseThrow(() -> new BadRequestException("Invalid reset token"));
        
        if (user.getResetTokenExpiry().isBefore(LocalDateTime.now())) {
            throw new BadRequestException("Reset token has expired");
        }
        
        user.setPassword(passwordEncoder.encode(newPassword));
        user.setResetToken(null);
        user.setResetTokenExpiry(null);
        userRepository.save(user);
        
        log.info("Password reset successfully for user: {}", user.getEmail());
    }
    
    @Transactional
    public AuthResponse refreshToken(String refreshToken) {
        String userEmail = jwtService.extractUsername(refreshToken);
        User user = userRepository.findByEmail(userEmail)
            .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        
        if (jwtService.isTokenValid(refreshToken, user)) {
            String newToken = jwtService.generateToken(user);
            String newRefreshToken = jwtService.generateRefreshToken(user);
            
            return AuthResponse.builder()
                .token(newToken)
                .refreshToken(newRefreshToken)
                .userId(user.getId())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .roles(user.getRoles())
                .build();
        }
        
        throw new UnauthorizedException("Invalid refresh token");
    }
    
    private String generateVerificationToken() {
        return UUID.randomUUID().toString();
    }
}