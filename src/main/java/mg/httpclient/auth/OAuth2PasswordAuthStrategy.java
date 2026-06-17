package mg.httpclient.auth;

import mg.httpclient.dto.ClientConfigDto;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.util.Map;
import java.util.Objects;

/**
 * OAuth2 Resource Owner Password Credentials flow.
 *
 * <pre>
 * POST /oauth/token
 * Content-Type: application/x-www-form-urlencoded
 * grant_type=password&username=...&password=...&client_id=...&client_secret=...
 * → {"access_token": "eyJ..."}
 * </pre>
 *
 * <p>{@code client_id}/{@code client_secret} are omitted if not set (public clients).
 */
public class OAuth2PasswordAuthStrategy implements AuthStrategy {

    @Override
    public String retrieveToken(ClientConfigDto config) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "password");
        form.add("username", config.getUsername());
        form.add("password", config.getPassword());
        if (config.getClientId() != null) {
            form.add("client_id", config.getClientId());
        }
        if (config.getClientSecret() != null) {
            form.add("client_secret", config.getClientSecret());
        }

        var response = new RestTemplate().exchange(
                config.getAuthUrl(),
                HttpMethod.POST,
                new HttpEntity<>(form, headers),
                new ParameterizedTypeReference<Map<String, Object>>() {}
        );

        Object value = Objects.requireNonNull(response.getBody()).get(config.getTokenField());
        return Objects.requireNonNull(value, "Token field '" + config.getTokenField() + "' not found").toString();
    }
}
