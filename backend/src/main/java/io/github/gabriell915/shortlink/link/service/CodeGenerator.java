package io.github.gabriell915.shortlink.link.service;

import java.security.SecureRandom;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class CodeGenerator {

    private static final String BASE62 = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";
    private static final int LENGTH = 7;

    private final SecureRandom random = new SecureRandom();

    public String next() {
        return random.ints(LENGTH, 0, BASE62.length())
                .mapToObj(index -> BASE62.substring(index, index + 1))
                .collect(Collectors.joining());
    }
}
