package mg.httpclient.token;

import mg.httpclient.auth.AuthStrategyFactory;
import mg.httpclient.dto.ClientConfigDto;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Application-scoped token cache.
 *
 * <p>Two calls carrying identical credentials (same {@link ClientConfigDto#cacheKey()})
 * share the same {@link TokenManager} and therefore the same cached token.
 */
@Component
public class TokenCache {

    private final AuthStrategyFactory strategyFactory;
    private final ConcurrentHashMap<String, TokenManager> cache = new ConcurrentHashMap<>();

    public TokenCache(AuthStrategyFactory strategyFactory) {
        this.strategyFactory = strategyFactory;
    }

    public String getToken(ClientConfigDto config) {
        TokenManager manager = cache.computeIfAbsent(
                config.cacheKey(),
                key -> new TokenManager(key, config, strategyFactory.get(config))
        );
        return manager.getToken();
    }
}
