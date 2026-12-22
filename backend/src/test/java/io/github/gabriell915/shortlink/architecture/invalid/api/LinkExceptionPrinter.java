package io.github.gabriell915.shortlink.architecture.invalid.api;

public class LinkExceptionPrinter {

    public String detail(IllegalArgumentException exception) {
        return exception.toString();
    }
}
