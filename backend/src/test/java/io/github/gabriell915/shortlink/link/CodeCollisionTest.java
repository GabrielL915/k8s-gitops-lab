package io.github.gabriell915.shortlink.link;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;

import io.github.gabriell915.shortlink.PostgresConfiguration;
import io.github.gabriell915.shortlink.link.service.CodeGenerator;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

@SpringBootTest(webEnvironment = RANDOM_PORT)
@AutoConfigureRestTestClient
@Import(PostgresConfiguration.class)
class CodeCollisionTest {

    private final RestTestClient client;
    private final CodeGenerator codes;

    @Autowired
    CodeCollisionTest(RestTestClient client, @MockitoBean CodeGenerator codes) {
        this.client = client;
        this.codes = codes;
    }

    @Test
    void takenCodeIsReplacedByANewOne() {
        given(codes.next()).willReturn("taken01", "taken01", "free001");

        createLink().expectStatus().isCreated();

        createLink().expectStatus().isCreated().expectBody().jsonPath("$.code").isEqualTo("free001");
    }

    @Test
    void givesUpWhenEveryCodeIsTaken() {
        given(codes.next()).willReturn("taken02");

        createLink().expectStatus().isCreated();

        createLink()
                .expectStatus()
                .isEqualTo(HttpStatus.SERVICE_UNAVAILABLE)
                .expectHeader()
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .jsonPath("$.detail")
                .isEqualTo("Não foi possível gerar um código para o link. Tente de novo em instantes.");
    }

    @Test
    void otherDatabaseErrorIsNotRetried() {
        given(codes.next()).willReturn("longer-than-16-chars", "free003");

        createLink()
                .expectStatus()
                .isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR)
                .expectHeader()
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody(String.class)
                .value(problem -> assertThat(problem).doesNotContain("SQL", "link", "value"));
    }

    private ResponseSpec createLink() {
        return client.post()
                .uri("/api/links")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("url", "https://example.com"))
                .exchange();
    }
}
