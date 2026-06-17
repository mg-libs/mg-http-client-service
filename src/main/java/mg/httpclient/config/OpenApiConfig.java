package mg.httpclient.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("MG HTTP Client Service")
                        .version("1.0.0")
                        .description("""
                                Service proxy HTTP agnostique en technologie.
                                Centralise l'acquisition et le cache des tokens Bearer.
                                N'importe quel langage peut appeler `POST /api/forward` pour faire
                                des requêtes authentifiées sans gérer les tokens lui-même.
                                """));
    }
}
