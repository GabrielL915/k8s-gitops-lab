package io.github.gabriell915.shortlink.link.service.dto;

import java.util.List;
import org.jspecify.annotations.Nullable;

public record LinkPageDto(List<LinkDto> items, @Nullable Long nextCursor) {

    public LinkPageDto {
        items = List.copyOf(items);
    }
}
