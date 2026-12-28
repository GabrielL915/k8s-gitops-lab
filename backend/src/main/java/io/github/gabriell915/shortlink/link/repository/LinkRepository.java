package io.github.gabriell915.shortlink.link.repository;

import io.github.gabriell915.shortlink.link.domain.Link;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface LinkRepository extends JpaRepository<Link, Long> {

    Optional<Link> findByCode(String code);

    List<Link> findByIdLessThanOrderByIdDesc(long id, Limit limit);

    @Modifying
    @Query(nativeQuery = true, value = """
            insert into link (code, target_url, created_at, expires_at)
            values (:#{#link.code}, :#{#link.targetUrl}, :#{#link.createdAt}, :#{#link.expiresAt})
            on conflict (code) do nothing
            """)
    int insertIfCodeIsFree(Link link);

    @Modifying
    @Query("update Link set clickCount = clickCount + 1 where code = :code")
    void countClick(String code);
}
