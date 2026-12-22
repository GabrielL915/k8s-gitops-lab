package io.github.gabriell915.shortlink.domain;

import java.time.Instant;
import java.util.Optional;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface LinkRepository extends JpaRepository<Link, Long> {

    Optional<Link> findByCode(String code);

    boolean existsByCode(String code);

    Slice<Link> findAllByOrderByIdDesc(Pageable pageable);

    @Modifying
    @Query(nativeQuery = true, value = """
            insert into link (code, target_url, created_at, expires_at)
            values (:code, :targetUrl, :createdAt, :expiresAt)
            on conflict (code) do nothing
            """)
    int insertIfCodeIsFree(String code, String targetUrl, Instant createdAt, @Nullable Instant expiresAt);

    @Query(nativeQuery = true, value = """
            update link
            set click_count = click_count + 1
            where code = :code and (expires_at is null or expires_at > :now)
            returning target_url
            """)
    Optional<String> countClick(String code, Instant now);
}
