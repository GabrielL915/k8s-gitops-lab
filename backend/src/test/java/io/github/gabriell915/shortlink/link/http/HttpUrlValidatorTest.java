package io.github.gabriell915.shortlink.link.http;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class HttpUrlValidatorTest {

    private static final ValidatorFactory FACTORY = Validation.buildDefaultValidatorFactory();
    private static final Validator VALIDATOR = FACTORY.getValidator();

    @AfterAll
    static void closeFactory() {
        FACTORY.close();
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "http://example.com",
                "HTTPS://example.com:8443/a?b=c#d",
                "http://127.0.0.1",
                "http://[::1]/",
                "https://example.com:1",
                "https://example.com:65535",
                "https://example.com/ação"
            })
    void acceptsAbsoluteHttpUrl(String url) {
        assertThat(isValid(url)).isTrue();
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(
            strings = {
                "",
                "   ",
                "javascript:alert(1)",
                "ftp://example.com",
                "/relativa",
                "//example.com",
                "example.com",
                "http:example.com",
                "http://",
                "https:///caminho",
                "https://example.com:0",
                "https://example.com:65536",
                "https://example.com:99999",
                "https://example.com/com espaço",
                " https://example.com",
                "https://example.com/\r\nSet-Cookie: a=b",
                "https://example.com/%zz"
            })
    void refusesAnythingElse(@Nullable String url) {
        assertThat(isValid(url)).isFalse();
    }

    @Test
    void acceptsAtMost2048Characters() {
        String longest = "https://example.com/".concat("a".repeat(2028));

        assertThat(isValid(longest)).isTrue();
        assertThat(isValid(longest + "a")).isFalse();
    }

    private static boolean isValid(@Nullable String url) {
        return VALIDATOR.validateValue(CreateLinkRequest.class, "url", url).isEmpty();
    }
}
