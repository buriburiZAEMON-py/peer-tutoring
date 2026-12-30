package edu.sst.peertutoringexchange.dto;

import edu.sst.peertutoringexchange.validation.TrimmedLength;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Body of POST /api/listings. Every editable listing detail and the owner ID are required. */
public record TutoringOfferCreateRequest(
        @NotBlank @TrimmedLength(min = 2, max = 100)
        String title,

        /* Topic and learner level. */
        @NotBlank @TrimmedLength(min = 5, max = 1000)
        String description,

        @NotNull @Size(max = 10)
        List<@NotBlank @TrimmedLength(min = 1, max = 40) String> tags,

        @NotNull @Positive
        Long ownerId
) {
}
