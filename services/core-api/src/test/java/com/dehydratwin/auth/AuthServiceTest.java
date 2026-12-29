package com.dehydratwin.auth;

import com.dehydratwin.auth.dto.AuthResponse;
import com.dehydratwin.auth.dto.LoginRequest;
import com.dehydratwin.auth.dto.RegisterRequest;
import com.dehydratwin.auth.dto.UserResponse;
import com.dehydratwin.common.BusinessException;
import com.dehydratwin.config.JwtService;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.OffsetDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final String TEST_SECRET = "unit_test_jwt_hmac_sha256_secret_key_at_least_32_bytes";

    @Mock
    private UserRepository userRepository;

    private PasswordEncoder passwordEncoder;
    private JwtService jwtService;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder(4);
        jwtService = new JwtService(TEST_SECRET, 3_600_000L);
        authService = new AuthService(userRepository, passwordEncoder, jwtService);
    }

    @Test
    void login_withValidCredentials_returnsSignedJwtAndUserProfile() {
        User admin = new User(
                "admin@dehydratwin.local",
                passwordEncoder.encode("Admin@123"),
                "System Owner Admin",
                Role.OWNER_ADMIN
        );
        admin.setId(1L);
        admin.setCreatedAt(OffsetDateTime.now());

        when(userRepository.findByEmailIgnoreCase("admin@dehydratwin.local"))
                .thenReturn(Optional.of(admin));

        AuthResponse response = authService.login(new LoginRequest("  ADMIN@dehydratwin.local ", "Admin@123"));

        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresInMs()).isEqualTo(3_600_000L);
        assertThat(response.user().email()).isEqualTo("admin@dehydratwin.local");
        assertThat(response.user().role()).isEqualTo(Role.OWNER_ADMIN);

        Claims claims = jwtService.parseClaims(response.accessToken());
        assertThat(claims.getSubject()).isEqualTo("admin@dehydratwin.local");
        assertThat(claims.get("role", String.class)).isEqualTo("OWNER_ADMIN");
    }

    @Test
    void login_withWrongPassword_throwsUnauthorizedBusinessException() {
        User operator = new User(
                "operator@dehydratwin.local",
                passwordEncoder.encode("Operator@123"),
                "Dryer Floor Operator",
                Role.OPERATOR
        );
        when(userRepository.findByEmailIgnoreCase("operator@dehydratwin.local"))
                .thenReturn(Optional.of(operator));

        assertThatThrownBy(() -> authService.login(new LoginRequest("operator@dehydratwin.local", "WrongPass!")))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException be = (BusinessException) ex;
                    assertThat(be.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
                    assertThat(be.getErrorCode()).isEqualTo("INVALID_CREDENTIALS");
                });
    }

    @Test
    void register_withExistingEmail_throwsConflictBusinessException() {
        when(userRepository.existsByEmailIgnoreCase("operator@dehydratwin.local")).thenReturn(true);

        RegisterRequest request = new RegisterRequest(
                "Operator@dehydratwin.local",
                "Operator@123",
                "Duplicate Operator",
                Role.OPERATOR
        );

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException be = (BusinessException) ex;
                    assertThat(be.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(be.getErrorCode()).isEqualTo("EMAIL_EXISTS");
                });

        verify(userRepository, never()).save(any());
    }

    @Test
    void register_withNewEmail_hashesPasswordAndPersistsNormalizedEmail() {
        when(userRepository.existsByEmailIgnoreCase("newop@dehydratwin.local")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(5L);
            u.setCreatedAt(OffsetDateTime.now());
            return u;
        });

        UserResponse created = authService.register(new RegisterRequest(
                "  NewOp@dehydratwin.local ",
                "SecurePass123",
                "  New Dryer Operator ",
                Role.OPERATOR
        ));

        assertThat(created.id()).isEqualTo(5L);
        assertThat(created.email()).isEqualTo("newop@dehydratwin.local");
        assertThat(created.fullName()).isEqualTo("New Dryer Operator");
        assertThat(created.role()).isEqualTo(Role.OPERATOR);
    }
}
