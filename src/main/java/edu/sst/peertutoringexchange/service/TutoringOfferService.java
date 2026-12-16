package edu.sst.peertutoringexchange.service;

import edu.sst.peertutoringexchange.dto.TutoringOfferCreateRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferPatchRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferReplaceRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferResponse;
import edu.sst.peertutoringexchange.entity.TutorProfile;
import edu.sst.peertutoringexchange.entity.TutoringOffer;
import edu.sst.peertutoringexchange.repository.TutorProfileRepository;
import edu.sst.peertutoringexchange.repository.TutoringOfferRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class TutoringOfferService {

    private final TutoringOfferRepository offerRepository;
    private final TutorProfileRepository profileRepository;

    public TutoringOfferService(TutoringOfferRepository offerRepository,
                                TutorProfileRepository profileRepository) {
        this.offerRepository = offerRepository;
        this.profileRepository = profileRepository;
    }

    @Transactional
    public TutoringOfferResponse create(TutoringOfferCreateRequest request) {
        TutorProfile owner = getOwner(request.ownerId());
        TutoringOffer offer = new TutoringOffer(
                request.title().trim(),
                request.description().trim(),
                TutorProfileService.normalizeTags(request.tags()),
                owner);
        return toResponse(offerRepository.save(offer));
    }

    public List<TutoringOfferResponse> findAll() {
        return offerRepository.findAll(Sort.by("id")).stream()
                .map(TutoringOfferService::toResponse)
                .toList();
    }

    public TutoringOfferResponse findById(Long id) {
        return toResponse(getOffer(id));
    }

    @Transactional
    public TutoringOfferResponse replace(Long id, TutoringOfferReplaceRequest request) {
        TutoringOffer offer = getOffer(id);
        TutorProfile owner = getOwner(request.ownerId());
        offer.setTitle(request.title().trim());
        offer.setDescription(request.description().trim());
        offer.setTags(TutorProfileService.normalizeTags(request.tags()));
        offer.setOwner(owner);
        return toResponse(offerRepository.save(offer));
    }

    @Transactional
    public TutoringOfferResponse patch(Long id, TutoringOfferPatchRequest request) {
        TutoringOffer offer = getOffer(id);
        if (request.title() != null) {
            offer.setTitle(request.title().trim());
        }
        if (request.description() != null) {
            offer.setDescription(request.description().trim());
        }
        if (request.tags() != null) {
            offer.setTags(TutorProfileService.normalizeTags(request.tags()));
        }
        if (request.ownerId() != null) {
            offer.setOwner(getOwner(request.ownerId()));
        }
        return toResponse(offerRepository.save(offer));
    }

    public List<TutoringOfferResponse> searchByTag(String tag) {
        return offerRepository.findDistinctByTag(tag.trim()).stream()
                .map(TutoringOfferService::toResponse)
                .toList();
    }

    /** Listings of one tutor; the owner must exist (404 otherwise), an owner without listings gives []. */
    public List<TutoringOfferResponse> findByOwnerId(Long ownerId) {
        if (!profileRepository.existsById(ownerId)) {
            throw ownerNotFound(ownerId);
        }
        return offerRepository.findByOwner_Id(ownerId).stream()
                .sorted(Comparator.comparing(TutoringOffer::getId))
                .map(TutoringOfferService::toResponse)
                .toList();
    }

    private TutoringOffer getOffer(Long id) {
        return offerRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Tutoring offer " + id + " not found"));
    }

    private TutorProfile getOwner(Long ownerId) {
        return profileRepository.findById(ownerId).orElseThrow(() -> ownerNotFound(ownerId));
    }

    private static ResponseStatusException ownerNotFound(Long ownerId) {
        return new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Tutor profile " + ownerId + " not found");
    }

    private static TutoringOfferResponse toResponse(TutoringOffer offer) {
        return new TutoringOfferResponse(
                offer.getId(),
                offer.getTitle(),
                offer.getDescription(),
                List.copyOf(offer.getTags()),
                offer.getOwner().getId());
    }
}
