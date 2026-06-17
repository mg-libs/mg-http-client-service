package mg.httpclient.auth;

import mg.httpclient.dto.ClientConfigDto;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.web.client.RestTemplate;

import java.util.Map;
import java.util.Objects;

/**
 * GET with Basic auth header.
 *
 * <pre>
 * GET /auth/token
 * Authorization: Basic base64(username:password)
 * → {"token": "eyJ..."}
 * </pre>
 */
public class BasicGetAuthStrategy implements AuthStrategy {

    @Override
    public String retrieveToken(ClientConfigDto config) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBasicAuth(config.getUsername(), config.getPassword());

        var response = new RestTemplate().exchange(
                config.getAuthUrl(),
                HttpMethod.GET,
                new HttpEntity<>(headers),
                new ParameterizedTypeReference<Map<String, String>>() {}
        );

        return Objects.requireNonNull(response.getBody()).get(config.getTokenField());
    }
}
