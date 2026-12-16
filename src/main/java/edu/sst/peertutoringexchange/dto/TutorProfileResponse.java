package edu.sst.peertutoringexchange.dto;

import java.util.List;

/** Tutor profile as returned by the API. */
public record TutorProfileResponse(
        Long id,
        String name,
        String email,
        String bio,
        List<String> tags
) {
}
