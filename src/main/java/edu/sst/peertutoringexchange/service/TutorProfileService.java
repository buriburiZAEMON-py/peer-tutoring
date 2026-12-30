package edu.sst.peertutoringexchange.service;

import edu.sst.peertutoringexchange.dto.TutorProfileCreateRequest;
import edu.sst.peertutoringexchange.dto.TutorProfilePageResponse;
import edu.sst.peertutoringexchange.dto.TutorProfilePatchRequest;
import edu.sst.peertutoringexchange.dto.TutorProfileReplaceRequest;
import edu.sst.peertutoringexchange.dto.TutorProfileResponse;
import edu.sst.peertutoringexchange.entity.TutorProfile;
import edu.sst.peertutoringexchange.exception.DuplicateTutorProfileEmailException;
import edu.sst.peertutoringexchange.exception.InvalidRequestException;
import edu.sst.peertutoringexchange.exception.TutorProfileNotFoundException;
import edu.sst.peertutoringexchange.repository.TutorProfileRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class TutorProfileService {

    private final TutorProfileRepository profileRepository;

    public TutorProfileService(TutorProfileRepository profileRepository) {
        this.profileRepository = profileRepository;
    }

    @Transactional
    public TutorProfileResponse create(TutorProfileCreateRequest request) {
        String email = normalizeEmail(request.email());
        ensureEmailAvailable(email, null);
        TutorProfile profile = new TutorProfile(
                request.name().trim(),
                email,
                request.bio().trim(),
                normalizeTags(request.tags()));
        return toResponse(save(profile));
    }

    public TutorProfilePageResponse findAll(int page, int size) {
        return TutorProfilePageResponse.from(
                Paging.fetch(page, size, profileRepository::findAll).map(TutorProfileService::toResponse));
    }

    public TutorProfileResponse findById(Long id) {
        return toResponse(getProfile(id));
    }

    @Transactional
    public TutorProfileResponse replace(Long id, TutorProfileReplaceRequest request) {
        TutorProfile profile = getProfile(id);
        String email = normalizeEmail(request.email());
        ensureEmailAvailable(email, id);
        profile.setName(request.name().trim());
        profile.setEmail(email);
        profile.setBio(request.bio().trim());
        profile.setTags(normalizeTags(request.tags()));
        return toResponse(save(profile));
    }

    /** Applies only the supplied fields; omitted fields keep their stored values. */
    @Transactional
    public TutorProfileResponse patch(Long id, TutorProfilePatchRequest request) {
        TutorProfile profile = getProfile(id);
        if (request.getEmail() != null) {
            String email = normalizeEmail(required("email", request.getEmail()));
            ensureEmailAvailable(email, id);
            profile.setEmail(email);
        }
        if (request.getName() != null) {
            profile.setName(required("name", request.getName()).trim());
        }
        if (request.getBio() != null) {
            profile.setBio(required("bio", request.getBio()).trim());
        }
        if (request.getTags() != null) {
            profile.setTags(normalizeTags(required("tags", request.getTags())));
        }
        return toResponse(save(profile));
    }

    public TutorProfilePageResponse searchByTag(String tag, int page, int size) {
        String trimmedTag = Paging.requireTag(tag);
        return TutorProfilePageResponse.from(
                Paging.fetch(page, size, pageable -> profileRepository.findDistinctByTag(trimmedTag, pageable))
                        .map(TutorProfileService::toResponse));
    }

    private TutorProfile getProfile(Long id) {
        Paging.requirePositiveId("id", id);
        return profileRepository.findById(id).orElseThrow(() -> new TutorProfileNotFoundException(id));
    }

    /** Rejects an email already used by another profile (case-insensitive). */
    private void ensureEmailAvailable(String email, Long currentProfileId) {
        profileRepository.findByEmailIgnoreCase(email)
                .filter(existing -> !existing.getId().equals(currentProfileId))
                .ifPresent(existing -> {
                    throw new DuplicateTutorProfileEmailException(email);
                });
    }

    /**
     * Flushes so the database's unique email constraint is checked inside this transaction.
     * A violation (for example two requests racing for one email) becomes a 409 and the transaction rolls back.
     */
    private TutorProfile save(TutorProfile profile) {
        try {
            return profileRepository.saveAndFlush(profile);
        } catch (DataIntegrityViolationException ex) {
            String cause = String.valueOf(ex.getMostSpecificCause().getMessage()).toUpperCase(Locale.ROOT);
            if (cause.contains("EMAIL")) {
                throw new DuplicateTutorProfileEmailException(profile.getEmail());
            }
            throw ex;
        }
    }

    /** A PATCH field that was sent as JSON null; validation normally rejects it before it reaches the service. */
    static <T> T required(String field, Optional<T> value) {
        return value.orElseThrow(() -> new InvalidRequestException(
                "Invalid " + field, Map.of(field, "must not be null")));
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    /** Trims each tag and drops repeats that differ only by case, keeping the first spelling. */
    static List<String> normalizeTags(List<String> tags) {
        Map<String, String> unique = new LinkedHashMap<>();
        for (String tag : tags) {
            String trimmed = tag.trim();
            unique.putIfAbsent(trimmed.toLowerCase(Locale.ROOT), trimmed);
        }
        return new ArrayList<>(unique.values());
    }

    private static TutorProfileResponse toResponse(TutorProfile profile) {
        return new TutorProfileResponse(
                profile.getId(),
                profile.getName(),
                profile.getEmail(),
                profile.getBio(),
                List.copyOf(profile.getTags()));
    }
}
