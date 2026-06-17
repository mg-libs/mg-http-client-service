package mg.httpclient.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Client configuration passed on each forward request.
 *
 * <p>Authentication credentials and token caching parameters.
 * Tokens are cached by the service so repeated calls with the same
 * config do not re-authenticate on every request.
 */
@Getter
@Setter
public class ClientConfigDto {

    @NotBlank
    private String baseUrl;

    /** Authentication endpoint (full URL). Not required for {@link AuthMethod#API_KEY} / {@link AuthMethod#BEARER_API_KEY}. */
    private String authUrl;

    /** Username / resource-owner login. Used by JSON_POST, BASIC_GET, FORM_POST, OAUTH2_PASSWORD. */
    private String username;

    /** Password. Used by JSON_POST, BASIC_GET, FORM_POST, OAUTH2_PASSWORD. */
    private String password;

    /** OAuth2 client identifier. Used by OAUTH2_CLIENT_CREDENTIALS and OAUTH2_PASSWORD. */
    private String clientId;

    /** OAuth2 client secret. Used by OAUTH2_CLIENT_CREDENTIALS and OAUTH2_PASSWORD. */
    private String clientSecret;

    /** Static API key. Used by API_KEY and BEARER_API_KEY. */
    private String apiKey;

    /**
     * Header name used to transmit the API key on every request.
     * Used by {@link AuthMethod#API_KEY} only. Default: {@code X-API-Key}.
     */
    private String apiKeyHeader = "X-API-Key";

    /** JSON field name containing the token in the auth response. Default: {@code token}. */
    private String tokenField = "token";

    /** Authentication mechanism. Default: {@code JSON_POST}. */
    private AuthMethod authMethod = AuthMethod.JSON_POST;

    /** Token validity in seconds. Default: 60. */
    private int tokenExpirationDelay = 60;

    /** Connect/read timeout in milliseconds. Default: 5000. */
    private int timeout = 5000;

    /**
     * Additional headers whose value is set to the token on every request
     * (e.g. {@code x-access-token}).
     */
    private List<String> additionalTokenHeaders = new ArrayList<>();

    /**
     * Static headers added to every forwarded request (name → value).
     */
    private Map<String, String> requestHeaders = new LinkedHashMap<>();

    public enum AuthMethod {
        JSON_POST,
        BASIC_GET,
        FORM_POST,
        OAUTH2_CLIENT_CREDENTIALS,
        OAUTH2_PASSWORD,
        /** Static API key injected via the header defined by {@code apiKeyHeader} (default: {@code X-API-Key}). */
        API_KEY,
        /** Static API key sent as {@code Authorization: Bearer <key>}. */
        BEARER_API_KEY
    }

    /**
     * Stable cache key derived from the credentials that identify an auth session.
     * Two calls with identical credentials will share the same cached token.
     */
    public String cacheKey() {
        return baseUrl + "|" + orEmpty(authUrl) + "|" + authMethod
                + "|" + orEmpty(username) + "|" + orEmpty(clientId) + "|" + orEmpty(apiKey);
    }

    private static String orEmpty(String s) {
        return s != null ? s : "";
    }
}
