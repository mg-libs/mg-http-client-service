package mg.httpclient.auth;

import mg.httpclient.dto.ClientConfigDto;

/**
 * {@link AuthStrategy} for static API key authentication.
 *
 * <p>No HTTP call is made — the configured {@code apiKey} value is returned directly.
 * Used by both {@code API_KEY} and {@code BEARER_API_KEY} auth methods; the difference
 * in header injection is handled by {@code ForwardService}.
 *
 * <ul>
 *   <li>{@code API_KEY}: key is set in the header defined by {@code apiKeyHeader} (default: {@code X-API-Key})</li>
 *   <li>{@code BEARER_API_KEY}: key is sent as {@code Authorization: Bearer <key>}</li>
 * </ul>
 */
public class ApiKeyAuthStrategy implements AuthStrategy {

    @Override
    public String retrieveToken(ClientConfigDto config) {
        String key = config.getApiKey();
        if (key == null || key.isBlank()) {
            throw new IllegalStateException(
                    "API_KEY / BEARER_API_KEY auth method requires 'apiKey' to be configured");
        }
        return key;
    }
}
