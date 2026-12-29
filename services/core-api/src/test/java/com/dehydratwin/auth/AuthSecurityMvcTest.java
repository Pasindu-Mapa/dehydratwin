package com.dehydratwin.auth;

import com.dehydratwin.auth.dto.AuthResponse;
import com.dehydratwin.auth.dto.RegisterRequest;
import com.dehydratwin.auth.dto.UserResponse;
import com.dehydratwin.common.CorrelationIdFilter;
import com.dehydratwin.common.GlobalExceptionHandler;
import com.dehydratwin.config.CorsConfig;
import com.dehydratwin.config.JwtAuthenticationFilter;
import com.dehydratwin.config.JwtService;
import com.dehydratwin.config.SecurityConfig;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.time.OffsetDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AuthController.class)
@Import({
        SecurityConfig.class,
        CorsConfig.class,
        GlobalExceptionHandler.class,
        CorrelationIdFilter.class,
        JwtAuthenticationFilter.class,
        JwtService.class
})
@TestPropertySource(properties = {
        "app.jwt.secret=mvc_test_jwt_hmac_sha256_secret_key_at_least_32_bytes_long",
        "app.jwt.expiration-ms=3600000"
})
class AuthSecurityMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtService jwtService;

    @MockBean
    private AuthService authService;

    @Test
    void login_withInvalidEmailFormat_returns400ValidationErrorWithFieldErrors() throws Exception {
        String payload = """
                {
                  "email": "not-an-email",
                  "password": "secret"
                }
                """;

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(header().exists(CorrelationIdFilter.HEADER_NAME))
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors.email").exists());
    }

    @Test
    void login_withValidPayload_returns200AndPropagatesCorrelationId() throws Exception {
        UserResponse userResp = new UserResponse(
                1L,
                "admin@dehydratwin.local",
                "System Owner Admin",
                Role.OWNER_ADMIN,
                OffsetDateTime.now()
        );
        when(authService.login(any())).thenReturn(new AuthResponse("mock.jwt.token", "Bearer", 3_600_000L, userResp));

        String payload = """
                {
                  "email": "admin@dehydratwin.local",
                  "password": "Admin@123"
                }
                """;

        mockMvc.perform(post("/api/v1/auth/login")
                        .header(CorrelationIdFilter.HEADER_NAME, "cid-week1-test-001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(header().string(CorrelationIdFilter.HEADER_NAME, "cid-week1-test-001"))
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.correlationId").value("cid-week1-test-001"))
                .andExpect(jsonPath("$.data.accessToken").value("mock.jwt.token"))
                .andExpect(jsonPath("$.data.user.passwordHash").doesNotExist());
    }

    @Test
    void me_withoutToken_returns401JsonErrorResponse() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists(CorrelationIdFilter.HEADER_NAME))
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.errorCode").value("UNAUTHORIZED"));
    }

    @Test
    void register_withOperatorJwt_returns403ForbiddenJsonErrorResponse() throws Exception {
        User operator = new User("operator@dehydratwin.local", "hash", "Operator", Role.OPERATOR);
        operator.setId(2L);
        String operatorJwt = jwtService.generateToken(operator);

        RegisterRequest request = new RegisterRequest(
                "op2@dehydratwin.local",
                "Operator@123",
                "Second Operator",
                Role.OPERATOR
        );

        mockMvc.perform(post("/api/v1/auth/register")
                        .header("Authorization", "Bearer " + operatorJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.errorCode").value("FORBIDDEN"));
    }

    @Test
    void register_withOwnerAdminJwt_returns201Created() throws Exception {
        User admin = new User("admin@dehydratwin.local", "hash", "Admin", Role.OWNER_ADMIN);
        admin.setId(1L);
        String adminJwt = jwtService.generateToken(admin);

        UserResponse created = new UserResponse(
                3L,
                "op2@dehydratwin.local",
                "Second Operator",
                Role.OPERATOR,
                OffsetDateTime.now()
        );
        when(authService.register(any())).thenReturn(created);

        RegisterRequest request = new RegisterRequest(
                "op2@dehydratwin.local",
                "Operator@123",
                "Second Operator",
                Role.OPERATOR
        );

        mockMvc.perform(post("/api/v1/auth/register")
                        .header("Authorization", "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.email").value("op2@dehydratwin.local"))
                .andExpect(jsonPath("$.data.role").value("OPERATOR"));
    }
}
