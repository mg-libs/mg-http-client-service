package mg.httpclient;

import mg.httpclient.dto.ClientConfigDto;
import mg.httpclient.dto.ForwardRequestDto;
import com.fasterxml.jackson.databind.ObjectMapper;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ForwardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private MockWebServer server;
    private String baseUrl;

    @BeforeEach
    void startServer() throws IOException {
        server = new MockWebServer();
        server.start();
        baseUrl = server.url("/").toString();
    }

    @AfterEach
    void stopServer() throws IOException {
        server.shutdown();
    }

    // -------------------------------------------------------------------------
    // JSON_POST (default) — token acquisition + API call
    // -------------------------------------------------------------------------

    @Test
    void jsonPost_acquiresTokenAndForwardsRequest() throws Exception {
        server.enqueue(tokenResponse("{\"token\":\"jwt-json\"}"));
        server.enqueue(apiResponse("{\"result\":\"ok\"}"));

        mockMvc.perform(post("/api/forward")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(buildRequest(baseUrl, "GET", "/data"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.body.result").value("ok"));

        RecordedRequest authReq = server.takeRequest();
        assertThat(authReq.getHeader(HttpHeaders.CONTENT_TYPE)).startsWith(MediaType.APPLICATION_JSON_VALUE);
        assertThat(authReq.getBody().readUtf8()).contains("\"username\"", "\"password\"");

        RecordedRequest apiReq = server.takeRequest();
        assertThat(apiReq.getHeader(HttpHeaders.AUTHORIZATION)).isEqualTo("Bearer jwt-json");
        assertThat(apiReq.getPath()).isEqualTo("/data");
    }

    // -------------------------------------------------------------------------
    // BASIC_GET
    // -------------------------------------------------------------------------

    @Test
    void basicGet_sendsBasicAuthHeader() throws Exception {
        server.enqueue(tokenResponse("{\"token\":\"jwt-basic\"}"));
        server.enqueue(apiResponse("{}"));

        ForwardRequestDto req = buildRequest(baseUrl, "GET", "/ping");
        req.getClient().setAuthMethod(ClientConfigDto.AuthMethod.BASIC_GET);

        mockMvc.perform(post("/api/forward")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());

        RecordedRequest authReq = server.takeRequest();
        assertThat(authReq.getMethod()).isEqualTo("GET");
        assertThat(authReq.getHeader(HttpHeaders.AUTHORIZATION)).startsWith("Basic ");

        RecordedRequest apiReq = server.takeRequest();
        assertThat(apiReq.getHeader(HttpHeaders.AUTHORIZATION)).isEqualTo("Bearer jwt-basic");
    }

    // -------------------------------------------------------------------------
    // FORM_POST
    // -------------------------------------------------------------------------

    @Test
    void formPost_sendsFormEncodedBody() throws Exception {
        server.enqueue(tokenResponse("{\"access_token\":\"jwt-form\"}"));
        server.enqueue(apiResponse("{}"));

        ForwardRequestDto req = buildRequest(baseUrl, "GET", "/ping");
        req.getClient().setAuthMethod(ClientConfigDto.AuthMethod.FORM_POST);
        req.getClient().setTokenField("access_token");

        mockMvc.perform(post("/api/forward")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());

        RecordedRequest authReq = server.takeRequest();
        assertThat(authReq.getMethod()).isEqualTo("POST");
        assertThat(authReq.getHeader(HttpHeaders.CONTENT_TYPE)).startsWith(MediaType.APPLICATION_FORM_URLENCODED_VALUE);
        assertThat(authReq.getBody().readUtf8()).contains("username=user", "password=pass");

        RecordedRequest apiReq = server.takeRequest();
        assertThat(apiReq.getHeader(HttpHeaders.AUTHORIZATION)).isEqualTo("Bearer jwt-form");
    }

    // -------------------------------------------------------------------------
    // OAUTH2_CLIENT_CREDENTIALS
    // -------------------------------------------------------------------------

    @Test
    void oauth2ClientCredentials_sendsGrantTypeAndClientCredentials() throws Exception {
        server.enqueue(tokenResponse("{\"access_token\":\"jwt-cc\"}"));
        server.enqueue(apiResponse("{}"));

        ForwardRequestDto req = buildRequest(baseUrl, "GET", "/ping");
        req.getClient().setUsername(null);
        req.getClient().setPassword(null);
        req.getClient().setClientId("my-app");
        req.getClient().setClientSecret("my-secret");
        req.getClient().setAuthMethod(ClientConfigDto.AuthMethod.OAUTH2_CLIENT_CREDENTIALS);
        req.getClient().setTokenField("access_token");

        mockMvc.perform(post("/api/forward")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());

        RecordedRequest authReq = server.takeRequest();
        String body = authReq.getBody().readUtf8();
        assertThat(body).contains("grant_type=client_credentials");
        assertThat(body).contains("client_id=my-app");
        assertThat(body).contains("client_secret=my-secret");

        RecordedRequest apiReq = server.takeRequest();
        assertThat(apiReq.getHeader(HttpHeaders.AUTHORIZATION)).isEqualTo("Bearer jwt-cc");
    }

    // -------------------------------------------------------------------------
    // OAUTH2_PASSWORD
    // -------------------------------------------------------------------------

    @Test
    void oauth2Password_sendsGrantTypeAndUserCredentials() throws Exception {
        server.enqueue(tokenResponse("{\"access_token\":\"jwt-pw\"}"));
        server.enqueue(apiResponse("{}"));

        ForwardRequestDto req = buildRequest(baseUrl, "GET", "/ping");
        req.getClient().setClientId("app");
        req.getClient().setClientSecret("secret");
        req.getClient().setAuthMethod(ClientConfigDto.AuthMethod.OAUTH2_PASSWORD);
        req.getClient().setTokenField("access_token");

        mockMvc.perform(post("/api/forward")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());

        RecordedRequest authReq = server.takeRequest();
        String body = authReq.getBody().readUtf8();
        assertThat(body).contains("grant_type=password");
        assertThat(body).contains("username=user");
        assertThat(body).contains("password=pass");
        assertThat(body).contains("client_id=app");
        assertThat(body).contains("client_secret=secret");
    }

    // -------------------------------------------------------------------------
    // API_KEY — key injected in custom header, no auth server call
    // -------------------------------------------------------------------------

    @Test
    void apiKey_injectsKeyInCustomHeader_noAuthCall() throws Exception {
        server.enqueue(apiResponse("{\"result\":\"ok\"}"));

        ForwardRequestDto req = buildRequest(baseUrl, "GET", "/data");
        req.getClient().setApiKey("my-api-key");
        req.getClient().setApiKeyHeader("X-API-Key");
        req.getClient().setAuthMethod(ClientConfigDto.AuthMethod.API_KEY);
        req.getClient().setTokenExpirationDelay(31536000);

        mockMvc.perform(post("/api/forward")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200));

        // Only one request — no auth server call
        assertThat(server.getRequestCount()).isEqualTo(1);
        RecordedRequest apiReq = server.takeRequest();
        assertThat(apiReq.getHeader("X-API-Key")).isEqualTo("my-api-key");
        assertThat(apiReq.getHeader(HttpHeaders.AUTHORIZATION)).isNull();
    }

    // -------------------------------------------------------------------------
    // BEARER_API_KEY — key sent as Authorization: Bearer, no auth server call
    // -------------------------------------------------------------------------

    @Test
    void bearerApiKey_sendsBearerHeader_noAuthCall() throws Exception {
        server.enqueue(apiResponse("{\"result\":\"ok\"}"));

        ForwardRequestDto req = buildRequest(baseUrl, "GET", "/data");
        req.getClient().setApiKey("static-bearer-key");
        req.getClient().setAuthMethod(ClientConfigDto.AuthMethod.BEARER_API_KEY);
        req.getClient().setTokenExpirationDelay(31536000);

        mockMvc.perform(post("/api/forward")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());

        assertThat(server.getRequestCount()).isEqualTo(1);
        RecordedRequest apiReq = server.takeRequest();
        assertThat(apiReq.getHeader(HttpHeaders.AUTHORIZATION)).isEqualTo("Bearer static-bearer-key");
    }

    // -------------------------------------------------------------------------
    // Token caching — auth called only once across multiple forward requests
    // -------------------------------------------------------------------------

    @Test
    void token_isCached_acrossMultipleForwardCalls() throws Exception {
        server.enqueue(tokenResponse("{\"token\":\"jwt-cached\"}"));
        server.enqueue(apiResponse("{}"));
        server.enqueue(apiResponse("{}"));

        ForwardRequestDto req = buildRequest(baseUrl, "GET", "/a");
        req.getClient().setTokenExpirationDelay(3600);
        String json = objectMapper.writeValueAsString(req);

        mockMvc.perform(post("/api/forward").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isOk());

        // Second call with identical credentials — should reuse cached token
        ForwardRequestDto req2 = buildRequest(baseUrl, "GET", "/b");
        req2.getClient().setTokenExpirationDelay(3600);
        mockMvc.perform(post("/api/forward")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req2)))
                .andExpect(status().isOk());

        // 1 auth + 2 api = 3 total
        assertThat(server.getRequestCount()).isEqualTo(3);
    }

    // -------------------------------------------------------------------------
    // Remote 4xx is forwarded, not thrown
    // -------------------------------------------------------------------------

    @Test
    void remote4xx_isPassedThrough_notThrown() throws Exception {
        server.enqueue(tokenResponse("{\"token\":\"jwt\"}"));
        server.enqueue(new MockResponse().setResponseCode(404).setBody("{\"error\":\"not found\"}")
                .setHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE));

        mockMvc.perform(post("/api/forward")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(buildRequest(baseUrl, "GET", "/missing"))))
                .andExpect(status().isOk()) // outer envelope is always 200
                .andExpect(jsonPath("$.status").value(404));
    }

    // -------------------------------------------------------------------------
    // Validation — missing required fields
    // -------------------------------------------------------------------------

    @Test
    void missingBaseUrl_returns400() throws Exception {
        ForwardRequestDto req = buildRequest(baseUrl, "GET", "/x");
        req.getClient().setBaseUrl(null);

        mockMvc.perform(post("/api/forward")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());
    }

    // -------------------------------------------------------------------------
    // Query params are appended to the URL
    // -------------------------------------------------------------------------

    @Test
    void queryParams_areAppendedToUrl() throws Exception {
        server.enqueue(tokenResponse("{\"token\":\"jwt\"}"));
        server.enqueue(apiResponse("{}"));

        ForwardRequestDto req = buildRequest(baseUrl, "GET", "/search");
        req.getParams().put("q", "test");
        req.getParams().put("page", "2");

        mockMvc.perform(post("/api/forward")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());

        server.takeRequest(); // auth
        RecordedRequest apiReq = server.takeRequest();
        assertThat(apiReq.getPath()).contains("q=test").contains("page=2");
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private ForwardRequestDto buildRequest(String baseUrl, String method, String path) {
        ClientConfigDto client = new ClientConfigDto();
        client.setBaseUrl(baseUrl);
        client.setAuthUrl(baseUrl + "auth/login");
        client.setUsername("user");
        client.setPassword("pass");

        ForwardRequestDto req = new ForwardRequestDto();
        req.setClient(client);
        req.setMethod(method);
        req.setPath(path);
        return req;
    }

    private MockResponse tokenResponse(String json) {
        return new MockResponse()
                .setHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .setBody(json);
    }

    private MockResponse apiResponse(String json) {
        return new MockResponse()
                .setHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .setBody(json);
    }
}
