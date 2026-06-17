package mg.httpclient.dto;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Map;

/**
 * Response from the remote API, passed back to the caller as-is.
 */
@Getter
@AllArgsConstructor
public class ForwardResponseDto {

    /** HTTP status code returned by the remote API. */
    private final int status;

    /** Response headers returned by the remote API. */
    private final Map<String, String> headers;

    /** Response body as JSON (null if empty). */
    private final JsonNode body;
}
