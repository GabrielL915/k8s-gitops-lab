package io.github.gabriell915.shortlink.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.time.Instant;
import org.jspecify.annotations.Nullable;
import org.springframework.util.Assert;

@Entity
public class Link {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private @Nullable Long id;

    @Column(nullable = false, updatable = false, length = 16)
    private String code;

    @Column(nullable = false, updatable = false, length = 2048)
    private String targetUrl;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected Link() {}

    public Link(String code, String targetUrl, Instant createdAt) {
        Assert.hasText(code, "O link precisa de um código.");
        Assert.hasText(targetUrl, "O link precisa de uma URL de destino.");
        this.code = code;
        this.targetUrl = targetUrl;
        this.createdAt = createdAt;
    }

    public String getCode() {
        return code;
    }

    public String getTargetUrl() {
        return targetUrl;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
