package edu.sst.peertutoringexchange.service;

import edu.sst.peertutoringexchange.dto.TutorProfileCreateRequest;
import edu.sst.peertutoringexchange.dto.TutorProfilePatchRequest;
import edu.sst.peertutoringexchange.dto.TutorProfileReplaceRequest;
import edu.sst.peertutoringexchange.dto.TutorProfileResponse;
import edu.sst.peertutoringexchange.entity.TutorProfile;
import edu.sst.peertutoringexchange.repository.TutorProfileRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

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

    public List<TutorProfileResponse> findAll() {
        return profileRepository.findAll(Sort.by("id")).stream()
                .map(TutorProfileService::toResponse)
                .toList();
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

    @Transactional
    public TutorProfileResponse patch(Long id, TutorProfilePatchRequest request) {
        TutorProfile profile = getProfile(id);
        if (request.name() != null) {
            profile.setName(request.name().trim());
        }
        if (request.email() != null) {
            String email = normalizeEmail(request.email());
            ensureEmailAvailable(email, id);
            profile.setEmail(email);
        }
        if (request.bio() != null) {
            profile.setBio(request.bio().trim());
        }
        if (request.tags() != null) {
            profile.setTags(normalizeTags(request.tags()));
        }
        return toResponse(save(profile));
    }

    public List<TutorProfileResponse> searchByTag(String tag) {
        return profileRepository.findDistinctByTag(tag.trim()).stream()
                .map(TutorProfileService::toResponse)
                .toList();
    }

    private TutorProfile getProfile(Long id) {
        return profileRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Tutor profile " + id + " not found"));
    }

    /** Rejects an email already used by another profile (case-insensitive). */
    private void ensureEmailAvailable(String email, Long currentProfileId) {
        profileRepository.findByEmailIgnoreCase(email)
                .filter(existing -> !existing.getId().equals(currentProfileId))
                .ifPresent(existing -> {
                    throw emailConflict(email);
                });
    }

    /** Flushes so the unique email constraint is checked here, even if two requests race. */
    private TutorProfile save(TutorProfile profile) {
        try {
            return profileRepository.saveAndFlush(profile);
        } catch (DataIntegrityViolationException ex) {
            throw emailConflict(profile.getEmail());
        }
    }

    private static ResponseStatusException emailConflict(String email) {
        return new ResponseStatusException(
                HttpStatus.CONFLICT, "Contact email " + email + " is already used by another profile");
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    /** Trims each tag and drops repeats that differ only by case, keeping the first spelling. */
    static List<String> normalizeTags(List<String> tags) {
        if (tags == null) {
            return new ArrayList<>();
        }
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
