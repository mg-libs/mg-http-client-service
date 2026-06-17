package mg.httpclient.token;

import mg.httpclient.auth.AuthStrategy;
import mg.httpclient.dto.ClientConfigDto;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import java.time.Instant;

/**
 * Manages the token lifecycle for one logical client configuration.
 *
 * <p>Fetched on first use, refreshed automatically before expiry.
 * Thread-safe via double-checked locking.
 */
public class TokenManager {

    private static final Log log = LogFactory.getLog(TokenManager.class);

    private final String clientName;
    private final ClientConfigDto config;
    private final AuthStrategy authStrategy;

    private volatile String token;
    private Instant expirationDate;

    public TokenManager(String clientName, ClientConfigDto config, AuthStrategy authStrategy) {
        this.clientName = clientName;
        this.config = config;
        this.authStrategy = authStrategy;
    }

    public String getToken() {
        if (isExpired()) {
            refresh();
        }
        return token;
    }

    private boolean isExpired() {
        return token == null || expirationDate == null || Instant.now().isAfter(expirationDate);
    }

    private synchronized void refresh() {
        // Double-check: another thread may have refreshed while we were waiting
        if (!isExpired()) return;

        log.info("[mg-http-client-service] Refreshing auth credential for client '" + clientName + "'");
        token = authStrategy.retrieveToken(config);
        expirationDate = Instant.now().plusSeconds(config.getTokenExpirationDelay());
    }
}
