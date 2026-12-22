package io.github.gabriell915.shortlink.architecture.invalid.api;

import java.util.List;
import java.util.stream.Stream;

public class LinkExceptionMapper {

    public List<String> details(Stream<IllegalArgumentException> exceptions) {
        return exceptions.map(Throwable::getLocalizedMessage).toList();
    }
}
