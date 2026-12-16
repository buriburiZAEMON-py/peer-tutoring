package edu.sst.peertutoringexchange.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Body of POST /api/profiles. Tags are optional on create and default to an empty list. */
public record TutorProfileCreateRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(max = 1000) String bio,
        @Size(max = 20) List<@NotBlank @Size(max = 50) String> tags
) {
}
