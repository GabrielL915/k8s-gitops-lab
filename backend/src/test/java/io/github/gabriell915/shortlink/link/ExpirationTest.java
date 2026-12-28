package io.github.gabriell915.shortlink.link;

import static org.mockito.BDDMockito.given;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;

import io.github.gabriell915.shortlink.PostgresConfiguration;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

@SpringBootTest(webEnvironment = RANDOM_PORT)
@AutoConfigureRestTestClient
@Import(PostgresConfiguration.class)
class ExpirationTest {

    private static final Instant NOW = Instant.parse("2020-01-01T12:00:00Z");
    private static final String EXPIRES_AT = "2020-01-01T13:00:00Z";

    private final RestTestClient client;
    private final Clock clock;

    @Autowired
    ExpirationTest(RestTestClient client, @MockitoBean Clock clock) {
        this.client = client;
        this.clock = clock;
    }

    @BeforeEach
    void startAtNow() {
        given(clock.instant()).willReturn(NOW);
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "2020-01-01T11:59:59Z",
                "2020-01-01T12:00:00Z",
                "2020-01-01T12:00:00.000000500Z",
                "+10000-01-01T00:00:00Z",
                "+294277-01-01T00:00:00Z"
            })
    void refusesExpirationOutOfRange(String expiresAt) {
        create(expiresAt)
                .expectStatus()
                .isBadRequest()
                .expectHeader()
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .jsonPath("$.errors.length()")
                .isEqualTo(1)
                .jsonPath("$.errors[0].field")
                .isEqualTo("expiresAt")
                .jsonPath("$.errors[0].message")
                .isEqualTo("Informe uma data no futuro, até o ano 9999.");
    }

    @ParameterizedTest
    @ValueSource(strings = {"2020-01-01T12:00:00.000001Z", "9999-12-31T23:59:59.999999Z"})
    void acceptsTheFirstAndTheLastExpiration(String expiresAt) {
        create(expiresAt)
                .expectStatus()
                .isCreated()
                .expectBody()
                .jsonPath("$.expiresAt")
                .isEqualTo(expiresAt);
    }

    @Test
    void redirectsUntilTheExpiration() {
        String path = createdPath(EXPIRES_AT);

        given(clock.instant()).willReturn(Instant.parse("2020-01-01T12:59:59.999Z"));
        client.get().uri(path).exchange().expectStatus().isEqualTo(HttpStatus.FOUND);

        given(clock.instant()).willReturn(Instant.parse(EXPIRES_AT));
        client.get()
                .uri(path)
                .exchange()
                .expectStatus()
                .isEqualTo(HttpStatus.GONE)
                .expectHeader()
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .jsonPath("$.detail")
                .isEqualTo("Link expirado.");
        client.head().uri(path).exchange().expectStatus().isEqualTo(HttpStatus.GONE);

        client.get()
                .uri("/api/links")
                .exchange()
                .expectBody()
                .jsonPath("$.items[0].code")
                .isEqualTo(path.substring("/r/".length()))
                .jsonPath("$.items[0].clickCount")
                .isEqualTo(1);
    }

    private String createdPath(String expiresAt) {
        HttpHeaders headers =
                create(expiresAt).expectStatus().isCreated().returnResult().getResponseHeaders();
        return Objects.requireNonNull(headers.getFirst(HttpHeaders.LOCATION));
    }

    private ResponseSpec create(String expiresAt) {
        return client.post()
                .uri("/api/links")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("url", "https://example.com", "expiresAt", expiresAt))
                .exchange();
    }
}
