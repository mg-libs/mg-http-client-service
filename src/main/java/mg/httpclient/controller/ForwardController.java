package mg.httpclient.controller;

import mg.httpclient.dto.ForwardRequestDto;
import mg.httpclient.dto.ForwardResponseDto;
import mg.httpclient.service.ForwardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Forward", description = "Proxy HTTP avec gestion automatique du token Bearer")
@RestController
@RequestMapping("/api/forward")
public class ForwardController {

    private final ForwardService forwardService;

    public ForwardController(ForwardService forwardService) {
        this.forwardService = forwardService;
    }

    @Operation(
            summary = "Forwarder une requête HTTP vers une API distante",
            description = """
                    Transmet la requête à l'API cible en injectant automatiquement le token Bearer.
                    Le token est mis en cache selon `tokenExpirationDelay` — l'authentification
                    n'est déclenchée qu'à l'expiration.

                    Le `status` dans la réponse reflète exactement le code HTTP retourné par l'API distante.
                    Les erreurs 4xx/5xx sont propagées dans `status` sans lever d'exception.
                    """,
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ForwardRequestDto.class),
                            examples = {
                                    @ExampleObject(
                                            name = "JSON_POST (défaut)",
                                            summary = "POST {username, password} en JSON",
                                            value = """
                                                    {
                                                      "client": {
                                                        "baseUrl": "https://api.example.com",
                                                        "authUrl": "https://api.example.com/auth/login",
                                                        "username": "user",
                                                        "password": "pass",
                                                        "authMethod": "JSON_POST",
                                                        "tokenField": "token",
                                                        "tokenExpirationDelay": 3600
                                                      },
                                                      "method": "GET",
                                                      "path": "/v1/orders",
                                                      "params": { "page": "1", "size": "20" }
                                                    }
                                                    """
                                    ),
                                    @ExampleObject(
                                            name = "BASIC_GET",
                                            summary = "GET avec Authorization: Basic",
                                            value = """
                                                    {
                                                      "client": {
                                                        "baseUrl": "https://api.example.com",
                                                        "authUrl": "https://api.example.com/auth/token",
                                                        "username": "user",
                                                        "password": "pass",
                                                        "authMethod": "BASIC_GET",
                                                        "tokenField": "token",
                                                        "tokenExpirationDelay": 1800
                                                      },
                                                      "method": "GET",
                                                      "path": "/v1/resources"
                                                    }
                                                    """
                                    ),
                                    @ExampleObject(
                                            name = "FORM_POST",
                                            summary = "POST username=…&password=… en form-urlencoded",
                                            value = """
                                                    {
                                                      "client": {
                                                        "baseUrl": "https://api.example.com",
                                                        "authUrl": "https://api.example.com/oauth/token",
                                                        "username": "user",
                                                        "password": "pass",
                                                        "authMethod": "FORM_POST",
                                                        "tokenField": "access_token",
                                                        "tokenExpirationDelay": 3600
                                                      },
                                                      "method": "POST",
                                                      "path": "/v1/orders",
                                                      "body": { "item": "book", "qty": 2 }
                                                    }
                                                    """
                                    ),
                                    @ExampleObject(
                                            name = "OAUTH2_CLIENT_CREDENTIALS",
                                            summary = "OAuth2 machine-to-machine (Keycloak, Auth0, Azure AD…)",
                                            value = """
                                                    {
                                                      "client": {
                                                        "baseUrl": "https://api.example.com",
                                                        "authUrl": "https://sso.example.com/realms/myrealm/protocol/openid-connect/token",
                                                        "clientId": "my-app",
                                                        "clientSecret": "my-secret",
                                                        "authMethod": "OAUTH2_CLIENT_CREDENTIALS",
                                                        "tokenField": "access_token",
                                                        "tokenExpirationDelay": 300
                                                      },
                                                      "method": "GET",
                                                      "path": "/v1/contracts"
                                                    }
                                                    """
                                    ),
                                    @ExampleObject(
                                            name = "OAUTH2_PASSWORD",
                                            summary = "OAuth2 Resource Owner Password (client public ou confidentiel)",
                                            value = """
                                                    {
                                                      "client": {
                                                        "baseUrl": "https://api.example.com",
                                                        "authUrl": "https://sso.example.com/realms/myrealm/protocol/openid-connect/token",
                                                        "username": "john",
                                                        "password": "secret",
                                                        "clientId": "my-app",
                                                        "clientSecret": "my-secret",
                                                        "authMethod": "OAUTH2_PASSWORD",
                                                        "tokenField": "access_token",
                                                        "tokenExpirationDelay": 300
                                                      },
                                                      "method": "PUT",
                                                      "path": "/v1/profile",
                                                      "body": { "email": "john@example.com" }
                                                    }
                                                    """
                                    ),
                                    @ExampleObject(
                                            name = "API_KEY",
                                            summary = "Clé API statique injectée dans un header personnalisé",
                                            value = """
                                                    {
                                                      "client": {
                                                        "baseUrl": "https://api.example.com",
                                                        "apiKey": "my-static-api-key",
                                                        "apiKeyHeader": "X-API-Key",
                                                        "authMethod": "API_KEY",
                                                        "tokenExpirationDelay": 31536000
                                                      },
                                                      "method": "GET",
                                                      "path": "/v1/data"
                                                    }
                                                    """
                                    ),
                                    @ExampleObject(
                                            name = "BEARER_API_KEY",
                                            summary = "Clé API statique envoyée en Authorization: Bearer",
                                            value = """
                                                    {
                                                      "client": {
                                                        "baseUrl": "https://api.example.com",
                                                        "apiKey": "my-static-key",
                                                        "authMethod": "BEARER_API_KEY",
                                                        "tokenExpirationDelay": 31536000
                                                      },
                                                      "method": "GET",
                                                      "path": "/v1/data"
                                                    }
                                                    """
                                    ),
                                    @ExampleObject(
                                            name = "Avec headers et token additionnel",
                                            summary = "Headers statiques + header x-access-token valorisé avec le token",
                                            value = """
                                                    {
                                                      "client": {
                                                        "baseUrl": "https://api.example.com",
                                                        "authUrl": "https://api.example.com/auth/login",
                                                        "username": "user",
                                                        "password": "pass",
                                                        "tokenExpirationDelay": 3600,
                                                        "requestHeaders": {
                                                          "x-api-version": "2",
                                                          "x-tenant-id": "acme"
                                                        },
                                                        "additionalTokenHeaders": ["x-access-token"]
                                                      },
                                                      "method": "GET",
                                                      "path": "/v1/data"
                                                    }
                                                    """
                                    )
                            }
                    )
            ),
            responses = {
                    @ApiResponse(
                            responseCode = "200",
                            description = "Requête forwardée — `status` contient le code HTTP de l'API distante",
                            content = @Content(
                                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                                    schema = @Schema(implementation = ForwardResponseDto.class),
                                    examples = @ExampleObject(value = """
                                            {
                                              "status": 200,
                                              "headers": { "Content-Type": "application/json" },
                                              "body": { "id": 42, "name": "exemple" }
                                            }
                                            """)
                            )
                    ),
                    @ApiResponse(responseCode = "400", description = "Corps de la requête invalide (champ obligatoire manquant)")
            }
    )
    @PostMapping
    public ResponseEntity<ForwardResponseDto> forward(@Valid @RequestBody ForwardRequestDto request) {
        ForwardResponseDto response = forwardService.forward(request);
        return ResponseEntity.ok(response);
    }
}
