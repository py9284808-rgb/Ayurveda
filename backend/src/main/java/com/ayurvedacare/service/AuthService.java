package com.ayurvedacare.service;

import com.ayurvedacare.dto.AuthDto;
import com.ayurvedacare.exception.ResourceNotFoundException;
import com.ayurvedacare.model.Business;
import com.ayurvedacare.model.Role;
import com.ayurvedacare.model.StoreStatus;
import com.ayurvedacare.model.User;
import com.ayurvedacare.repository.BusinessRepository;
import com.ayurvedacare.repository.UserRepository;
import com.ayurvedacare.security.CustomUserPrincipal;
import com.ayurvedacare.security.JwtTokenProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final BusinessRepository businessRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    public AuthService(UserRepository userRepository,
                       BusinessRepository businessRepository,
                       PasswordEncoder passwordEncoder,
                       JwtTokenProvider jwtTokenProvider) {
        this.userRepository = userRepository;
        this.businessRepository = businessRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @Transactional
    public AuthDto.AuthResponse register(AuthDto.RegisterRequest request) {
        String email = request.getEmail().toLowerCase().trim();
        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("User with email '" + email + "' already exists");
        }

        // Salted bcrypt password hashing (FR-02)
        String passwordHash = passwordEncoder.encode(request.getPassword());
        User user = new User(request.getName(), email, passwordHash, request.getRole(), null);
        user = userRepository.save(user);

        // If registered as Business Owner, establish discrete Business document (FR-06)
        Long businessId = null;
        String businessSlug = null;
        if (request.getRole() == Role.BUSINESS_OWNER) {
            String bName = request.getBusinessName() != null ? request.getBusinessName().trim() : user.getName() + " Store";
            String bSlug = request.getBusinessSlug() != null ? request.getBusinessSlug().trim().toLowerCase() :
                    bName.toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");

            if (businessRepository.existsBySlug(bSlug)) {
                bSlug = bSlug + "-" + System.currentTimeMillis() % 1000;
            }

            Business business = new Business(user.getId(), bName, bSlug, "Authentic Ayurvedic formulation and wellness products.");
            business.setStoreStatus(StoreStatus.PUBLISHED);
            business.setShippingPolicy("Standard delivery within 3-5 business days across domestic zones.");
            business.setReturnPolicy("Returns accepted within 7 days of delivery for unsealed herbal containers.");
            business.setDisclaimerPolicy("Statements on this storefront have not been evaluated by statutory drug authorities. These products are not intended to diagnose, treat, cure, or prevent any medical disease.");
            business = businessRepository.save(business);

            businessId = business.getId();
            businessSlug = business.getSlug();

            user.setBusinessId(businessId);
            userRepository.save(user);
        }

        String token = jwtTokenProvider.generateToken(user.getId(), user.getEmail(), user.getRole().name(), businessId);
        return new AuthDto.AuthResponse(token, user.getId(), user.getName(), user.getEmail(), user.getRole().name(), businessId, businessSlug);
    }

    public AuthDto.AuthResponse login(AuthDto.LoginRequest request) {
        String email = request.getEmail().toLowerCase().trim();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));

        if (!user.isActive()) {
            throw new BadCredentialsException("Account has been disabled by platform administrator");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid email or password");
        }

        String businessSlug = null;
        if (user.getBusinessId() != null) {
            businessSlug = businessRepository.findById(user.getBusinessId())
                    .map(Business::getSlug)
                    .orElse(null);
        }

        String token = jwtTokenProvider.generateToken(user.getId(), user.getEmail(), user.getRole().name(), user.getBusinessId());
        return new AuthDto.AuthResponse(token, user.getId(), user.getName(), user.getEmail(), user.getRole().name(), user.getBusinessId(), businessSlug);
    }

    public User getProfile(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
    }

    @Transactional
    public User updateProfile(Long userId, AuthDto.ProfileUpdateRequest request) {
        User user = getProfile(userId);
        if (request.getName() != null && !request.getName().isBlank()) {
            user.setName(request.getName().trim());
        }
        if (request.getPhone() != null) {
            user.setPhone(request.getPhone().trim());
        }
        if (request.getShippingAddress() != null) {
            user.setShippingAddress(request.getShippingAddress().trim());
        }
        return userRepository.save(user);
    }
}
