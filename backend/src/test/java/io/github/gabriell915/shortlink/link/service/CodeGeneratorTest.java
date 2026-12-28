package io.github.gabriell915.shortlink.link.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class CodeGeneratorTest {

    @Test
    void codesAreSevenBase62CharactersAndDoNotRepeat() {
        CodeGenerator generator = new CodeGenerator();

        assertThat(Stream.generate(generator::next).limit(1_000))
                .allMatch(code -> code.matches("[0-9A-Za-z]{7}"))
                .doesNotHaveDuplicates();
    }
}
