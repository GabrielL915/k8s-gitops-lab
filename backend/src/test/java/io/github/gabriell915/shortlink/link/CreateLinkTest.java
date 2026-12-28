package io.github.gabriell915.shortlink.link;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;

import io.github.gabriell915.shortlink.PostgresConfiguration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Objects;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

@SpringBootTest(webEnvironment = RANDOM_PORT)
@AutoConfigureRestTestClient
@Import(PostgresConfiguration.class)
class CreateLinkTest {

    private final RestTestClient client;

    @Autowired
    CreateLinkTest(RestTestClient client) {
        this.client = client;
    }

    @Test
    void createsLink() {
        post("{\"url\": \"https://example.com/a?b=c\"}")
                .expectStatus()
                .isCreated()
                .expectBody(new ParameterizedTypeReference<Map<String, Object>>() {})
                .consumeWith(result -> {
                    Map<String, Object> link = Objects.requireNonNull(result.getResponseBody());
                    assertThat(link)
                            .containsOnlyKeys("code", "url", "createdAt", "expiresAt", "clickCount")
                            .containsEntry("url", "https://example.com/a?b=c")
                            .containsEntry("expiresAt", null)
                            .containsEntry("clickCount", 0);
                    assertThat(link.get("code")).asString().matches("[0-9A-Za-z]{7}");
                    assertThat(Instant.parse((String) link.get("createdAt")))
                            .isCloseTo(Instant.now(), within(1, ChronoUnit.MINUTES));
                    assertThat(result.getResponseHeaders().getFirst(HttpHeaders.LOCATION))
                            .isEqualTo("/r/" + link.get("code"));
                });
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "{}",
                "{\"url\": null}",
                "{\"url\": \"\"}",
                "{\"url\": \"javascript:alert(1)\"}",
                "{\"url\": \"/relativa\"}",
                "{\"url\": \"https://example.com/com espaço\"}"
            })
    void refusesInvalidUrl(String body) {
        post(body)
                .expectStatus()
                .isBadRequest()
                .expectHeader()
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .jsonPath("$.errors.length()")
                .isEqualTo(1)
                .jsonPath("$.errors[0].field")
                .isEqualTo("url")
                .jsonPath("$.errors[0].message")
                .isEqualTo("Informe uma URL completa, com http ou https e até 2048 caracteres.");
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"url\": ", "null", "[]"})
    void refusesMalformedBody(String body) {
        post(body)
                .expectStatus()
                .isBadRequest()
                .expectHeader()
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody(String.class)
                .value(problem -> assertThat(problem).doesNotContain("JSON", "shortlink"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"amanhã", "2999-01-01", "2999-01-01T10:00"})
    void refusesExpirationThatIsNotAnInstant(String expiresAt) {
        post("{\"url\": \"https://example.com\", \"expiresAt\": \"%s\"}".formatted(expiresAt))
                .expectStatus()
                .isBadRequest()
                .expectHeader()
                .contentType(MediaType.APPLICATION_PROBLEM_JSON);
    }

    private ResponseSpec post(String body) {
        return client.post()
                .uri("/api/links")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .exchange();
    }
}
