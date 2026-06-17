package mg.httpclient.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Describes the HTTP request to forward to a remote API.
 *
 * <pre>{@code
 * POST /api/forward
 * {
 *   "client": {
 *     "baseUrl": "https://api.example.com",
 *     "authUrl": "https://api.example.com/auth/login",
 *     "username": "user",
 *     "password": "pass",
 *     "authMethod": "JSON_POST",
 *     "tokenField": "token",
 *     "tokenExpirationDelay": 60,
 *     "requestHeaders": { "x-api-version": "2" }
 *   },
 *   "method": "POST",
 *   "path": "/v1/orders",
 *   "params":  { "dryRun": "true" },
 *   "body":    { "item": "book", "qty": 2 }
 * }
 * }</pre>
 */
@Getter
@Setter
public class ForwardRequestDto {

    @NotNull
    @Valid
    private ClientConfigDto client;

    /** HTTP method: GET, POST, PUT, PATCH, DELETE. */
    @NotBlank
    private String method;

    /** Path relative to {@code client.baseUrl}, must start with {@code /}. */
    @NotBlank
    private String path;

    /** Query string parameters appended to the URL. */
    private Map<String, String> params = new LinkedHashMap<>();

    /** Request body — any valid JSON (object, array, primitive, or null). */
    private JsonNode body;
}
