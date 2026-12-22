package io.github.gabriell915.shortlink;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;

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
                .expectBody(new ParameterizedTypeReference<Map<String, String>>() {})
                .consumeWith(result -> {
                    Map<String, String> link = Objects.requireNonNull(result.getResponseBody());
                    assertThat(link)
                            .containsOnlyKeys("code", "url", "createdAt")
                            .containsEntry("url", "https://example.com/a?b=c");
                    assertThat(link.get("code")).matches("[0-9A-Za-z]{7}");
                    assertThat(Instant.parse(link.get("createdAt")))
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

    private ResponseSpec post(String body) {
        return client.post()
                .uri("/api/links")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .exchange();
    }
}
