package com.dehydratwin.kinetics;

import com.dehydratwin.common.BusinessException;
import com.dehydratwin.common.CorrelationIdFilter;
import com.dehydratwin.kinetics.dto.MlKineticsRequest;
import com.dehydratwin.kinetics.dto.MlKineticsResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class MlEngineClient {

    private static final Logger log = LoggerFactory.getLogger(MlEngineClient.class);

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public MlEngineClient(
            @Qualifier("mlEngineRestClient") RestClient restClient,
            ObjectMapper objectMapper
    ) {
        this.restClient = restClient;
        this.objectMapper = objectMapper;
    }

    public MlKineticsResponse fitKinetics(MlKineticsRequest request) {
        try {
            MlKineticsResponse response = restClient.post()
                    .uri("/ml/kinetics/fit")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header(CorrelationIdFilter.HEADER_NAME, CorrelationIdFilter.currentCorrelationId())
                    .body(request)
                    .retrieve()
                    .body(MlKineticsResponse.class);

            if (response == null) {
                throw new BusinessException(
                        HttpStatus.BAD_GATEWAY,
                        "ML_ENGINE_EMPTY_RESPONSE",
                        "Scientific curve-fitting engine returned an empty response"
                );
            }
            return response;
        } catch (HttpClientErrorException ex) {
            String detail = extractDetailMessage(ex.getResponseBodyAsString());
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "KINETICS_FIT_REJECTED",
                    detail
            );
        } catch (HttpServerErrorException ex) {
            log.error("ML engine returned 5xx status {}: {}", ex.getStatusCode(), ex.getResponseBodyAsString());
            throw new BusinessException(
                    HttpStatus.BAD_GATEWAY,
                    "ML_ENGINE_ERROR",
                    "Scientific curve-fitting engine encountered an internal error"
            );
        } catch (ResourceAccessException ex) {
            log.warn("ML engine unreachable or timed out: {}", ex.getMessage());
            throw new BusinessException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "ML_ENGINE_UNAVAILABLE",
                    "Scientific curve-fitting service is temporarily unavailable"
            );
        } catch (RestClientException ex) {
            log.error("Unexpected RestClient error calling ML engine", ex);
            throw new BusinessException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "ML_ENGINE_UNAVAILABLE",
                    "Unable to communicate with scientific curve-fitting service"
            );
        }
    }

    private String extractDetailMessage(String responseBody) {
        if (responseBody == null || responseBody.isBlank()) {
            return "Kinetics observations were rejected by scientific engine";
        }
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            if (root.hasNonNull("detail")) {
                JsonNode detail = root.get("detail");
                return detail.isTextual() ? detail.asText() : detail.toString();
            }
        } catch (Exception ignored) {
            // Fall through to generic safe message
        }
        return "Kinetics observations were rejected by scientific engine";
    }
}
