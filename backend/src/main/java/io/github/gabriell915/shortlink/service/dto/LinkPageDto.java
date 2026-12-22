package io.github.gabriell915.shortlink.service.dto;

import java.util.List;

public record LinkPageDto(List<LinkDto> items, boolean hasNext) {}
