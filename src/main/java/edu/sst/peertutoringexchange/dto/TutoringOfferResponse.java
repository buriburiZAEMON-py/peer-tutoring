package edu.sst.peertutoringexchange.dto;

import java.util.List;

/** Tutoring offer (listing) as returned by the API; {@code ownerId} is the owning tutor profile's ID. */
public record TutoringOfferResponse(
        Long id,
        String title,
        String description,
        List<String> tags,
        Long ownerId
) {
}
