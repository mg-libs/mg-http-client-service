package mg.httpclient.service;

import mg.httpclient.dto.ClientConfigDto;
import mg.httpclient.dto.ForwardRequestDto;
import mg.httpclient.dto.ForwardResponseDto;
import mg.httpclient.token.TokenCache;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResponseErrorHandler;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Forwards an HTTP request to the target API, injecting the bearer token,
 * and returns the response (status + headers + body) to the caller.
 *
 * <p>Remote 4xx/5xx are not thrown — they are passed through as-is so the
 * caller receives the exact status code from the upstream service.
 */
@Service
public class ForwardService {

    private final TokenCache tokenCache;
    private final ObjectMapper objectMapper;

    public ForwardService(TokenCache tokenCache, ObjectMapper objectMapper) {
        this.tokenCache = tokenCache;
        this.objectMapper = objectMapper;
    }

    public ForwardResponseDto forward(ForwardRequestDto request) {
        ClientConfigDto client = request.getClient();
        String token = tokenCache.getToken(client);

        // Build URL
        UriComponentsBuilder uriBuilder = UriComponentsBuilder
                .fromUriString(client.getBaseUrl())
                .path(request.getPath());
        if (request.getParams() != null) {
            request.getParams().forEach(uriBuilder::queryParam);
        }
        URI uri = uriBuilder.build(true).toUri();

        // Build headers
        org.springframework.http.HttpHeaders httpHeaders = new org.springframework.http.HttpHeaders();

        ClientConfigDto.AuthMethod authMethod = client.getAuthMethod() != null
                ? client.getAuthMethod()
                : ClientConfigDto.AuthMethod.JSON_POST;

        if (authMethod == ClientConfigDto.AuthMethod.API_KEY) {
            // Static key injected in the configured custom header (default: X-API-Key)
            httpHeaders.set(client.getApiKeyHeader(), token);
        } else {
            // Bearer token for all other methods (including BEARER_API_KEY)
            httpHeaders.setBearerAuth(token);
            // Additional headers carrying the token value
            if (client.getAdditionalTokenHeaders() != null) {
                client.getAdditionalTokenHeaders().forEach(h -> httpHeaders.set(h, token));
            }
        }

        // Static client headers
        if (client.getRequestHeaders() != null) {
            client.getRequestHeaders().forEach(httpHeaders::set);
        }

        org.springframework.http.HttpEntity<JsonNode> entity =
                new org.springframework.http.HttpEntity<>(request.getBody(), httpHeaders);

        RestTemplate restTemplate = buildPassThroughRestTemplate();

        ResponseEntity<String> response = restTemplate.exchange(
                uri,
                HttpMethod.valueOf(request.getMethod().toUpperCase()),
                entity,
                String.class
        );

        JsonNode responseBody = parseBody(response.getBody());
        Map<String, String> responseHeaders = extractHeaders(response.getHeaders());

        return new ForwardResponseDto(
                response.getStatusCode().value(),
                responseHeaders,
                responseBody
        );
    }

    private RestTemplate buildPassThroughRestTemplate() {
        RestTemplate restTemplate = new RestTemplate();
        // Never throw on 4xx/5xx — pass the status through to the caller
        restTemplate.setErrorHandler(new ResponseErrorHandler() {
            @Override
            public boolean hasError(ClientHttpResponse response) {
                return false;
            }

            @Override
            public void handleError(ClientHttpResponse response) {
                // no-op: errors are forwarded as ForwardResponseDto
            }
        });
        return restTemplate;
    }

    private JsonNode parseBody(String raw) {
        if (raw == null || raw.isBlank()) return null;
        try {
            return objectMapper.readTree(raw);
        } catch (Exception e) {
            return objectMapper.getNodeFactory().textNode(raw);
        }
    }

    private Map<String, String> extractHeaders(org.springframework.http.HttpHeaders headers) {
        Map<String, String> result = new LinkedHashMap<>();
        headers.forEach((name, values) -> {
            if (!values.isEmpty()) result.put(name, values.get(0));
        });
        return result;
    }
}
