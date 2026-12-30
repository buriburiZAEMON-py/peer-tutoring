package edu.sst.peertutoringexchange.service;

import edu.sst.peertutoringexchange.exception.InvalidRequestException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** Shared paging rules for the collection endpoints: page >= 0, size 1-100, sorted by generated ID ascending. */
final class Paging {

    static final int MAX_SIZE = 100;
    private static final Sort BY_ID = Sort.by(Sort.Direction.ASC, "id");

    private Paging() {
    }

    /**
     * Runs a paged repository query. A page whose offset is too large for the database to address
     * is answered with empty content and the real totals, like any other out-of-range page.
     */
    static <T> Page<T> fetch(int page, int size, Function<Pageable, Page<T>> query) {
        if (page < 0) {
            throw new InvalidRequestException("Invalid paging", Map.of("page", "must be greater than or equal to 0"));
        }
        if (size < 1 || size > MAX_SIZE) {
            throw new InvalidRequestException("Invalid paging", Map.of("size", "must be between 1 and " + MAX_SIZE));
        }
        Pageable pageable = PageRequest.of(page, size, BY_ID);
        if (pageable.getOffset() > Integer.MAX_VALUE - size) {
            long total = query.apply(PageRequest.of(0, 1, BY_ID)).getTotalElements();
            return new PageImpl<>(List.of(), pageable, total);
        }
        return query.apply(pageable);
    }

    static void requirePositiveId(String field, Long id) {
        if (id == null || id <= 0) {
            throw new InvalidRequestException("Invalid " + field, Map.of(field, "must be greater than 0"));
        }
    }

    static String requireTag(String tag) {
        String trimmed = tag == null ? "" : tag.trim();
        if (trimmed.isEmpty() || trimmed.length() > 40) {
            throw new InvalidRequestException("Invalid tag", Map.of("tag", "must be between 1 and 40 characters after trimming"));
        }
        return trimmed;
    }
}
