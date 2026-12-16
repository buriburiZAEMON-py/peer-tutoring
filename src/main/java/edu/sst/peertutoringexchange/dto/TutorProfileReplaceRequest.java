package edu.sst.peertutoringexchange.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Body of PUT /api/profiles/{id}. Carries the full editable state, so every field is required. */
public record TutorProfileReplaceRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(max = 1000) String bio,
        @NotNull @Size(max = 20) List<@NotBlank @Size(max = 50) String> tags
) {
}
