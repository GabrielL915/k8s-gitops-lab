package io.github.gabriell915.shortlink.link;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;

import io.github.gabriell915.shortlink.PostgresConfiguration;
import io.github.gabriell915.shortlink.link.repository.LinkRepository;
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
import org.springframework.test.json.JsonCompareMode;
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

        assertThat(firstPage()).isEqualTo(new LinkPage(List.of(created), null));
    }

    @Test
    void emptyListHasNoNextCursor() {
        client.get()
                .uri("/api/links")
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody()
                .json("{\"items\": [], \"nextCursor\": null}", JsonCompareMode.STRICT);
    }

    @ParameterizedTest
    @ValueSource(ints = {20, 21, 41})
    void pagesShowEveryLinkOnceFromNewestToOldest(int count) {
        List<Map<String, @Nullable Object>> newestFirst = createLinks(count);

        LinkPage page = firstPage();
        for (int start = 0; start < count; start += 20) {
            int end = Math.min(start + 20, count);
            assertThat(page.items()).isEqualTo(newestFirst.subList(start, end));
            if (end < count) {
                page = pageAfter(page);
            }
        }

        assertThat(page.nextCursor()).isNull();
    }

    @Test
    void linkCreatedBetweenTwoReadsDoesNotMoveTheNextPage() {
        List<Map<String, @Nullable Object>> newestFirst = createLinks(21);
        LinkPage first = firstPage();

        createLinks(1);

        assertThat(pageAfter(first)).isEqualTo(new LinkPage(newestFirst.subList(20, 21), null));
    }

    @Test
    void cursorBeforeTheOldestLinkGivesAnEmptyPage() {
        createLinks(1);

        assertThat(get("/api/links?cursor=1")).isEqualTo(new LinkPage(List.of(), null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1"})
    void refusesCursorBelowOneAsAnInvalidField(String cursor) {
        client.get()
                .uri("/api/links?cursor={cursor}", cursor)
                .exchange()
                .expectStatus()
                .isBadRequest()
                .expectHeader()
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .jsonPath("$.detail")
                .isEqualTo("Há campos inválidos na requisição.")
                .jsonPath("$.errors.length()")
                .isEqualTo(1)
                .jsonPath("$.errors[0].field")
                .isEqualTo("cursor")
                .jsonPath("$.errors[0].message")
                .isEqualTo("Informe um cursor maior que zero.");
    }

    @ParameterizedTest
    @ValueSource(strings = {"abc", "9223372036854775808"})
    void refusesCursorThatIsNotANumber(String cursor) {
        client.get()
                .uri("/api/links?cursor={cursor}", cursor)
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

    private LinkPage firstPage() {
        return get("/api/links");
    }

    private LinkPage pageAfter(LinkPage page) {
        return get("/api/links?cursor=" + Objects.requireNonNull(page.nextCursor()));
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

    record LinkPage(
            List<Map<String, @Nullable Object>> items,
            @Nullable Long nextCursor) {}
}
