package io.github.gabriell915.shortlink.link;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;

import io.github.gabriell915.shortlink.PostgresConfiguration;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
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
    void countsEachRedirect() {
        String path = create("https://example.com");

        open(path);
        open(path);

        expectClicks(path, 2);
    }

    @Test
    void headAnswersLikeGetWithoutCounting() {
        String path = create("https://example.com");

        client.head()
                .uri(path)
                .exchange()
                .expectStatus()
                .isEqualTo(HttpStatus.FOUND)
                .expectHeader()
                .valueEquals(HttpHeaders.LOCATION, "https://example.com");

        expectClicks(path, 0);
    }

    @Test
    void concurrentRedirectsLoseNoClicks() throws Exception {
        String path = create("https://example.com");
        Callable<HttpStatusCode> click = () -> open(path);

        try (ExecutorService visitors = Executors.newFixedThreadPool(16)) {
            for (Future<HttpStatusCode> answer : visitors.invokeAll(Collections.nCopies(200, click))) {
                assertThat(answer.get()).isEqualTo(HttpStatus.FOUND);
            }
        }

        expectClicks(path, 200);
    }

    @Test
    void unknownCodeAnswersNotFound() {
        String path = create("https://example.com");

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
        expectClicks(path, 0);
    }

    private HttpStatusCode open(String path) {
        return client.get().uri(path).exchange().returnResult().getStatus();
    }

    private void expectClicks(String path, int clicks) {
        client.get()
                .uri("/api/links")
                .exchange()
                .expectBody()
                .jsonPath("$.items[0].code")
                .isEqualTo(path.substring("/r/".length()))
                .jsonPath("$.items[0].clickCount")
                .isEqualTo(clicks);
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
