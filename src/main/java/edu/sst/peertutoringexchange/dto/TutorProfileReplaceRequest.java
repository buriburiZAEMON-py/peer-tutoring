package edu.sst.peertutoringexchange.dto;

import edu.sst.peertutoringexchange.validation.TrimmedLength;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Body of PUT /api/profiles/{id}. Full replacement: the same rules as create. */
public record TutorProfileReplaceRequest(
        @NotBlank @TrimmedLength(min = 2, max = 100)
        String name,

        @NotBlank @Email @Size(max = 254)
        String email,

        @NotBlank @TrimmedLength(min = 5, max = 1000)
        String bio,

        @NotNull @Size(max = 10)
        List<@NotBlank @TrimmedLength(min = 1, max = 40) String> tags
) {
}
