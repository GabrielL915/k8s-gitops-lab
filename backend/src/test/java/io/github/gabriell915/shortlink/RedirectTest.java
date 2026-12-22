package io.github.gabriell915.shortlink;

import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;

import java.util.Map;
import java.util.Objects;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;

@SpringBootTest(webEnvironment = RANDOM_PORT)
@AutoConfigureRestTestClient
@Import(PostgresConfiguration.class)
class RedirectTest {

    private final RestTestClient client;

    @Autowired
    RedirectTest(RestTestClient client) {
        this.client = client;
    }

    @ParameterizedTest
    @CsvSource({
        "https://example.com/a?b=c#d, https://example.com/a?b=c#d",
        "https://example.com/ação, https://example.com/a%C3%A7%C3%A3o"
    })
    void redirectsToTheTargetUrl(String url, String location) {
        client.get()
                .uri(create(url))
                .exchange()
                .expectStatus()
                .isEqualTo(HttpStatus.FOUND)
                .expectHeader()
                .valueEquals(HttpHeaders.LOCATION, location)
                .expectHeader()
                .valueEquals(HttpHeaders.CACHE_CONTROL, "no-store");
    }

    @Test
    void unknownCodeAnswersNotFound() {
        client.get()
                .uri("/r/unknown")
                .exchange()
                .expectStatus()
                .isNotFound()
                .expectHeader()
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .jsonPath("$.detail")
                .isEqualTo("Link não encontrado.");
    }

    private String create(String url) {
        HttpHeaders headers = client.post()
                .uri("/api/links")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("url", url))
                .exchange()
                .expectStatus()
                .isCreated()
                .returnResult()
                .getResponseHeaders();
        return Objects.requireNonNull(headers.getFirst(HttpHeaders.LOCATION));
    }
}
