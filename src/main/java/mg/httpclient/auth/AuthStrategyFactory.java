package mg.httpclient.auth;

import mg.httpclient.dto.ClientConfigDto;
import mg.httpclient.dto.ClientConfigDto.AuthMethod;
import org.springframework.stereotype.Component;

/**
 * Selects the appropriate {@link AuthStrategy} for a given auth method.
 */
@Component
public class AuthStrategyFactory {

    private static final AuthStrategy JSON_POST   = new JsonPostAuthStrategy();
    private static final AuthStrategy BASIC_GET   = new BasicGetAuthStrategy();
    private static final AuthStrategy FORM_POST   = new FormPostAuthStrategy();
    private static final AuthStrategy OAUTH2_CC   = new OAuth2ClientCredentialsAuthStrategy();
    private static final AuthStrategy OAUTH2_PW   = new OAuth2PasswordAuthStrategy();
    private static final AuthStrategy API_KEY     = new ApiKeyAuthStrategy();

    public AuthStrategy get(ClientConfigDto config) {
        AuthMethod method = config.getAuthMethod() != null ? config.getAuthMethod() : AuthMethod.JSON_POST;
        return switch (method) {
            case BASIC_GET                 -> BASIC_GET;
            case FORM_POST                 -> FORM_POST;
            case OAUTH2_CLIENT_CREDENTIALS -> OAUTH2_CC;
            case OAUTH2_PASSWORD           -> OAUTH2_PW;
            case API_KEY, BEARER_API_KEY   -> API_KEY;
            default                        -> JSON_POST;
        };
    }
}
