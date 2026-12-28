package io.github.gabriell915.shortlink.link.domain;

import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.time.Instant;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class LinkTest {

    private static final Instant NOW = Instant.parse("2020-01-01T12:00:00Z");

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void refusesBlankCode(String code) {
        assertThatIllegalArgumentException().isThrownBy(() -> new Link(code, "https://example.com", NOW, null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void refusesBlankTargetUrl(String targetUrl) {
        assertThatIllegalArgumentException().isThrownBy(() -> new Link("abc1234", targetUrl, NOW, null));
    }
}
