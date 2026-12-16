package edu.sst.peertutoringexchange.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Body of PATCH /api/listings/{id}. Every field is optional: a missing field or an explicit
 * {@code null} leaves the stored value unchanged. A supplied field is validated like on create.
 */
public record TutoringOfferPatchRequest(
        @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") @Size(max = 150) String title,
        @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") @Size(max = 1000) String description,
        @Size(max = 20) List<@NotBlank @Size(max = 50) String> tags,
        @Positive Long ownerId
) {
}
