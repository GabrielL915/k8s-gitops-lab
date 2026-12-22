package io.github.gabriell915.shortlink;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;

import io.github.gabriell915.shortlink.domain.LinkRepository;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.IntStream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;

@SpringBootTest(webEnvironment = RANDOM_PORT)
@AutoConfigureRestTestClient
@Import(PostgresConfiguration.class)
class ListLinksTest {

    private final RestTestClient client;
    private final LinkRepository links;

    @Autowired
    ListLinksTest(RestTestClient client, LinkRepository links) {
        this.client = client;
        this.links = links;
    }

    @BeforeEach
    void removeEveryLink() {
        links.deleteAllInBatch();
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "{\"url\": \"https://example.com\"}",
                "{\"url\": \"https://example.com\", \"expiresAt\": \"2999-12-31T23:59:59.123456789Z\"}",
                "{\"url\": \"https://example.com\", \"expiresAt\": \"2999-12-31T23:59:59.999999999-03:00\"}"
            })
    void listsTheLinkExactlyAsItWasCreated(String body) {
        Map<String, @Nullable Object> created = create(body);

        assertThat(page(0)).isEqualTo(new LinkPage(List.of(created), false));
    }

    @Test
    void twentyLinksFitInOnePage() {
        List<Map<String, @Nullable Object>> newestFirst = createLinks(20);

        assertThat(page(0)).isEqualTo(new LinkPage(newestFirst, false));
        assertThat(page(1)).isEqualTo(new LinkPage(List.of(), false));
    }

    @Test
    void twentyFirstLinkGoesToTheNextPage() {
        List<Map<String, @Nullable Object>> newestFirst = createLinks(21);

        assertThat(page(0)).isEqualTo(new LinkPage(newestFirst.subList(0, 20), true));
        assertThat(page(1)).isEqualTo(new LinkPage(newestFirst.subList(20, 21), false));
    }

    @Test
    void firstPageIsTheDefault() {
        List<Map<String, @Nullable Object>> newestFirst = createLinks(1);

        assertThat(get("/api/links")).isEqualTo(new LinkPage(newestFirst, false));
    }

    @Test
    void lastAcceptedPageIsEmpty() {
        createLinks(1);

        assertThat(page(107_374_182)).isEqualTo(new LinkPage(List.of(), false));
    }

    @ParameterizedTest
    @ValueSource(strings = {"-1", "abc", "1.5", "107374183", "2147483647", "2147483648"})
    void refusesInvalidPage(String page) {
        client.get()
                .uri("/api/links?page={page}", page)
                .exchange()
                .expectStatus()
                .isBadRequest()
                .expectHeader()
                .contentType(MediaType.APPLICATION_PROBLEM_JSON);
    }

    private List<Map<String, @Nullable Object>> createLinks(int count) {
        return IntStream.range(0, count)
                .mapToObj(number -> create("{\"url\": \"https://example.com/%d\"}".formatted(number)))
                .toList()
                .reversed();
    }

    private Map<String, @Nullable Object> create(String body) {
        return Objects.requireNonNull(client.post()
                .uri("/api/links")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .exchange()
                .expectStatus()
                .isCreated()
                .expectBody(new ParameterizedTypeReference<Map<String, @Nullable Object>>() {})
                .returnResult()
                .getResponseBody());
    }

    private LinkPage page(int page) {
        return get("/api/links?page=" + page);
    }

    private LinkPage get(String uri) {
        return Objects.requireNonNull(client.get()
                .uri(uri)
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody(LinkPage.class)
                .returnResult()
                .getResponseBody());
    }

    record LinkPage(List<Map<String, @Nullable Object>> items, boolean hasNext) {}
}
