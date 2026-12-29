package com.dehydratwin.security;

import com.dehydratwin.auth.Role;
import com.dehydratwin.auth.User;
import com.dehydratwin.batch.BatchService;
import com.dehydratwin.batch.BatchStatus;
import com.dehydratwin.batch.PublicTraceController;
import com.dehydratwin.batch.dto.PublicTraceResponse;
import com.dehydratwin.common.CorrelationIdFilter;
import com.dehydratwin.common.GlobalExceptionHandler;
import com.dehydratwin.config.CorsConfig;
import com.dehydratwin.config.JwtAuthenticationFilter;
import com.dehydratwin.config.JwtService;
import com.dehydratwin.config.SecurityConfig;
import com.dehydratwin.haccp.AuditEventController;
import com.dehydratwin.haccp.AuditEventService;
import com.dehydratwin.haccp.CorrectiveActionStatus;
import com.dehydratwin.haccp.HaccpController;
import com.dehydratwin.haccp.HaccpService;
import com.dehydratwin.haccp.dto.CorrectiveActionResponse;
import com.dehydratwin.profile.ProfileController;
import com.dehydratwin.profile.ProfileService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {
        ProfileController.class,
        HaccpController.class,
        AuditEventController.class,
        PublicTraceController.class
})
@Import({
        SecurityConfig.class,
        CorsConfig.class,
        GlobalExceptionHandler.class,
        CorrelationIdFilter.class,
        JwtAuthenticationFilter.class,
        JwtService.class
})
@TestPropertySource(properties = {
        "app.jwt.secret=week2_mvc_test_jwt_hmac_sha256_secret_key_at_least_32_bytes",
        "app.jwt.expiration-ms=3600000"
})
class Week2SecurityMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockBean
    private ProfileService profileService;

    @MockBean
    private HaccpService haccpService;

    @MockBean
    private AuditEventService auditEventService;

    @MockBean
    private BatchService batchService;

    private String operatorJwt;
    private String adminJwt;

    @BeforeEach
    void setUpTokens() {
        User operator = new User("operator@dehydratwin.local", "hash", "Operator", Role.OPERATOR);
        operator.setId(2L);
        operatorJwt = jwtService.generateToken(operator);

        User admin = new User("admin@dehydratwin.local", "hash", "Owner Admin", Role.OWNER_ADMIN);
        admin.setId(1L);
        adminJwt = jwtService.generateToken(admin);
    }

    @Test
    void tc03_operatorCannotApproveHoldBatch_returns403Forbidden() throws Exception {
        mockMvc.perform(post("/api/v1/batches/10/approve")
                        .header("Authorization", "Bearer " + operatorJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"PASSED\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.errorCode").value("FORBIDDEN"));
    }

    @Test
    void tc03_operatorCannotWriteProfilesOrReadAuditEvents_returns403Forbidden() throws Exception {
        String machinePayload = """
                {
                  "name": "Dryer C",
                  "dryerType": "HEAT_PUMP_DRYER",
                  "trayCount": 10,
                  "maxTempC": 65.0,
                  "ratedPowerKw": 2.0,
                  "electricityRateLkrPerKwh": 45.0
                }
                """;

        mockMvc.perform(post("/api/v1/machines")
                        .header("Authorization", "Bearer " + operatorJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(machinePayload))
                .andExpect(status().isForbidden());

        String foodPayload = """
                {
                  "name": "Mango Slices",
                  "category": "FRUIT",
                  "targetAwMax": 0.65,
                  "maxSafeTempC": 60.0
                }
                """;

        mockMvc.perform(post("/api/v1/foods")
                        .header("Authorization", "Bearer " + operatorJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(foodPayload))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/audit-events")
                        .header("Authorization", "Bearer " + operatorJwt))
                .andExpect(status().isForbidden());
    }

    @Test
    void ownerAdminCanApproveHoldBatch_returns200Ok() throws Exception {
        CorrectiveActionResponse resolved = new CorrectiveActionResponse(
                302L,
                10L,
                202L,
                "Extended drying 45 mins",
                new BigDecimal("0.5600"),
                CorrectiveActionStatus.APPROVED,
                "operator@dehydratwin.local",
                "admin@dehydratwin.local",
                BatchStatus.PASSED,
                OffsetDateTime.now()
        );
        when(haccpService.approveOrRejectBatch(eq(10L), any(), any())).thenReturn(resolved);

        mockMvc.perform(post("/api/v1/batches/10/approve")
                        .header("Authorization", "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"PASSED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.currentBatchStatus").value("PASSED"))
                .andExpect(jsonPath("$.data.status").value("APPROVED"));
    }

    @Test
    void tc04_publicQrTraceEndpoint_isUnauthenticatedAndNeverLeaksSensitiveFields() throws Exception {
        PublicTraceResponse trace = new PublicTraceResponse(
                "BTH-20261229-AA11BB",
                "Ginger Slices",
                "VEGETABLE_SPICE",
                "Cabinet Tray Dryer A",
                "ELECTRIC_TRAY_DRYER",
                BatchStatus.PASSED,
                new BigDecimal("15.0000"),
                new BigDecimal("0.6000"),
                new BigDecimal("0.5600"),
                true,
                true,
                OffsetDateTime.now(),
                OffsetDateTime.now(),
                "Informational HACCP traceability summary."
        );
        when(batchService.getPublicTrace("safe-public-token-123")).thenReturn(trace);

        mockMvc.perform(get("/api/v1/public/trace/safe-public-token-123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.batchCode").value("BTH-20261229-AA11BB"))
                .andExpect(jsonPath("$.data.status").value("PASSED"))
                .andExpect(content().string(not(containsString("passwordHash"))))
                .andExpect(content().string(not(containsString("@dehydratwin.local"))))
                .andExpect(content().string(not(containsString("electricityRateLkrPerKwh"))))
                .andExpect(content().string(not(containsString("estCostLkr"))));
    }
}
