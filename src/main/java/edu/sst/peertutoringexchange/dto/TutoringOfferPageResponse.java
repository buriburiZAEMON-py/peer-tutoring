package edu.sst.peertutoringexchange.dto;

import org.springframework.data.domain.Page;

import java.util.List;

/** One page of tutoring offers. {@code page} is zero-based; with no matches, totalPages is 0 and first/last are true. */
public record TutoringOfferPageResponse(
        List<TutoringOfferResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {

    public static TutoringOfferPageResponse from(Page<TutoringOfferResponse> result) {
        int page = result.getNumber();
        int totalPages = result.getTotalPages();
        boolean noMatches = result.getTotalElements() == 0;
        return new TutoringOfferPageResponse(
                result.getContent(),
                page,
                result.getSize(),
                result.getTotalElements(),
                totalPages,
                noMatches || page == 0,
                noMatches || page >= totalPages - 1);
    }
}
