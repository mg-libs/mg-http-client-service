# mg-http-client-service

Service HTTP proxy agnostique en technologie. Centralise l'acquisition et le cache des tokens Bearer pour le compte de n'importe quel client (Java, Python, PHP, Node.js…).

## Principe

Au lieu d'implémenter la gestion des tokens dans chaque projet, vous déléguez tous vos appels HTTP authentifiés à ce service via un unique endpoint `POST /api/forward`.

```
Votre app  →  POST /api/forward  →  mg-http-client-service  →  API distante
                                         (gère le token)
```

Le service récupère et met en cache le token automatiquement. Deux appels avec les mêmes credentials partagent le même token — l'authentification n'est déclenchée qu'à l'expiration.

## Démarrage

```bash
mvn spring-boot:run
```

Le service écoute sur le port **8090** par défaut (`application.yml`).

### Build

```bash
mvn package
java -jar target/mg-http-client-service-1.0.0-SNAPSHOT.jar
```

## API

### `POST /api/forward`

#### Corps de la requête

```json
{
  "client": {
    "baseUrl": "https://api.example.com",
    "authUrl": "https://api.example.com/auth/login",
    "username": "user",
    "password": "pass",
    "authMethod": "JSON_POST",
    "tokenField": "token",
    "tokenExpirationDelay": 3600,
    "timeout": 5000,
    "additionalTokenHeaders": [],
    "requestHeaders": {
      "x-api-version": "2"
    }
  },
  "method": "GET",
  "path": "/v1/resources",
  "params": {
    "page": "1",
    "size": "20"
  },
  "body": null
}
```

| Champ | Obligatoire | Description |
|-------|-------------|-------------|
| `client.baseUrl` | oui | URL de base de l'API cible |
| `client.authUrl` | selon méthode | URL complète de l'endpoint d'authentification (non requis pour `API_KEY`/`BEARER_API_KEY`) |
| `client.username` | selon méthode | Login utilisateur |
| `client.password` | selon méthode | Mot de passe |
| `client.clientId` | selon méthode | Client ID OAuth2 |
| `client.clientSecret` | selon méthode | Client Secret OAuth2 |
| `client.apiKey` | selon méthode | Clé API statique (pour `API_KEY` et `BEARER_API_KEY`) |
| `client.apiKeyHeader` | non | Nom du header pour la clé API (défaut : `X-API-Key`, uniquement pour `API_KEY`) |
| `client.authMethod` | non | Méthode d'auth (défaut : `JSON_POST`) |
| `client.tokenField` | non | Champ JSON contenant le token (défaut : `token`) |
| `client.tokenExpirationDelay` | non | Durée de validité du token en secondes (défaut : `60`) |
| `client.timeout` | non | Timeout en millisecondes (défaut : `5000`) |
| `client.additionalTokenHeaders` | non | Headers supplémentaires à valoriser avec le token |
| `client.requestHeaders` | non | Headers statiques ajoutés à chaque requête |
| `method` | oui | Méthode HTTP : `GET`, `POST`, `PUT`, `PATCH`, `DELETE` |
| `path` | oui | Chemin relatif à `baseUrl` |
| `params` | non | Paramètres de query string |
| `body` | non | Corps de la requête (tout JSON valide) |

#### Réponse

```json
{
  "status": 200,
  "headers": {
    "Content-Type": "application/json"
  },
  "body": {
    "id": 1,
    "name": "exemple"
  }
}
```

Le `status` reflète exactement le code HTTP retourné par l'API distante. Les erreurs 4xx/5xx sont propagées dans `status` sans lever d'exception.

## Méthodes d'authentification

| `authMethod` | Description | Champs requis |
|---|---|---|
| `JSON_POST` (défaut) | POST `{"username":"…","password":"…"}` en JSON | `username`, `password` |
| `BASIC_GET` | GET avec header `Authorization: Basic …` | `username`, `password` |
| `FORM_POST` | POST `username=…&password=…` en form-urlencoded | `username`, `password` |
| `OAUTH2_CLIENT_CREDENTIALS` | POST `grant_type=client_credentials&client_id=…&client_secret=…` | `clientId`, `clientSecret` |
| `OAUTH2_PASSWORD` | POST `grant_type=password&username=…&password=…` | `username`, `password` (+ `clientId`/`clientSecret` optionnels) |
| `API_KEY` | Clé statique injectée dans le header `apiKeyHeader` (défaut : `X-API-Key`) | `apiKey` |
| `BEARER_API_KEY` | Clé statique envoyée en `Authorization: Bearer <key>` | `apiKey` |

## Exemples

### Appel GET simple

```bash
curl -X POST http://localhost:8090/api/forward \
  -H "Content-Type: application/json" \
  -d '{
    "client": {
      "baseUrl": "https://api.example.com",
      "authUrl": "https://api.example.com/auth/login",
      "username": "user",
      "password": "pass"
    },
    "method": "GET",
    "path": "/v1/orders"
  }'
```

### POST avec body

```bash
curl -X POST http://localhost:8090/api/forward \
  -H "Content-Type: application/json" \
  -d '{
    "client": {
      "baseUrl": "https://api.example.com",
      "authUrl": "https://sso.example.com/realms/myrealm/protocol/openid-connect/token",
      "clientId": "my-app",
      "clientSecret": "my-secret",
      "authMethod": "OAUTH2_CLIENT_CREDENTIALS",
      "tokenField": "access_token",
      "tokenExpirationDelay": 300
    },
    "method": "POST",
    "path": "/v1/orders",
    "body": { "item": "book", "qty": 2 }
  }'
```

### API KEY statique

```bash
curl -X POST http://localhost:8090/api/forward \
  -H "Content-Type: application/json" \
  -d '{
    "client": {
      "baseUrl": "https://api.example.com",
      "apiKey": "my-static-key",
      "authMethod": "BEARER_API_KEY",
      "tokenExpirationDelay": 31536000
    },
    "method": "GET",
    "path": "/v1/data"
  }'
```

### Depuis Python

```python
import requests

response = requests.post("http://localhost:8090/api/forward", json={
    "client": {
        "baseUrl": "https://api.example.com",
        "authUrl": "https://api.example.com/auth/login",
        "username": "user",
        "password": "pass",
        "tokenExpirationDelay": 3600
    },
    "method": "GET",
    "path": "/v1/resources",
    "params": {"page": "1"}
})

data = response.json()
print(data["status"])  # code HTTP de l'API distante
print(data["body"])
```

## Cache des tokens

Les tokens sont mis en cache en mémoire par combinaison `baseUrl + authUrl + authMethod + username/clientId`. Tant que le token n'est pas expiré (`tokenExpirationDelay`), aucun nouvel appel d'authentification n'est effectué.

Le cache est partagé entre tous les appelants du service — si deux applications utilisent les mêmes credentials, elles partagent le même token.

Pour `API_KEY` et `BEARER_API_KEY`, la clé est statique — aucun appel d'authentification n'est effectué, la clé est injectée directement sur chaque requête.

## Tests

```bash
mvn test
```

11 tests couvrant : JSON_POST, BASIC_GET, FORM_POST, OAUTH2_CLIENT_CREDENTIALS, OAUTH2_PASSWORD, API_KEY, BEARER_API_KEY, cache de token, propagation des erreurs 4xx, validation, query params.
