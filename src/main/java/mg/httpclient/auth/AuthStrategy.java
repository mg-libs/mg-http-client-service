package mg.httpclient.auth;

import mg.httpclient.dto.ClientConfigDto;

/**
 * Strategy for retrieving a bearer token from an authentication endpoint.
 */
@FunctionalInterface
public interface AuthStrategy {
    String retrieveToken(ClientConfigDto config);
}
