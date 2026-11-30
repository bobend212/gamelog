package com.matkon.gamelog.infrastructure.common;

import com.matkon.gamelog.domain.common.model.PageResult;
import org.springframework.data.domain.Page;

import java.util.function.Function;

public final class PageResults {

    private PageResults() {
    }

    public static <E, T> PageResult<T> from(Page<E> page, Function<E, T> mapper) {
        return new PageResult<>(
                page.getContent().stream().map(mapper).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages()
        );
    }
}
