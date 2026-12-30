package edu.sst.peertutoringexchange.service;

import edu.sst.peertutoringexchange.dto.TutoringOfferCreateRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferPageResponse;
import edu.sst.peertutoringexchange.dto.TutoringOfferPatchRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferReplaceRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferResponse;
import edu.sst.peertutoringexchange.entity.TutorProfile;
import edu.sst.peertutoringexchange.entity.TutoringOffer;
import edu.sst.peertutoringexchange.exception.TutorProfileNotFoundException;
import edu.sst.peertutoringexchange.exception.TutoringOfferNotFoundException;
import edu.sst.peertutoringexchange.repository.TutorProfileRepository;
import edu.sst.peertutoringexchange.repository.TutoringOfferRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static edu.sst.peertutoringexchange.service.TutorProfileService.normalizeTags;
import static edu.sst.peertutoringexchange.service.TutorProfileService.required;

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
                normalizeTags(request.tags()),
                owner);
        return toResponse(offerRepository.save(offer));
    }

    public TutoringOfferPageResponse findAll(int page, int size) {
        return TutoringOfferPageResponse.from(
                Paging.fetch(page, size, offerRepository::findAll).map(TutoringOfferService::toResponse));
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
        offer.setTags(normalizeTags(request.tags()));
        offer.setOwner(owner);
        return toResponse(offerRepository.save(offer));
    }

    /** Applies only the supplied fields; omitted fields keep their stored values. */
    @Transactional
    public TutoringOfferResponse patch(Long id, TutoringOfferPatchRequest request) {
        TutoringOffer offer = getOffer(id);
        TutorProfile newOwner = request.getOwnerId() == null
                ? null
                : getOwner(required("ownerId", request.getOwnerId()));
        if (request.getTitle() != null) {
            offer.setTitle(required("title", request.getTitle()).trim());
        }
        if (request.getDescription() != null) {
            offer.setDescription(required("description", request.getDescription()).trim());
        }
        if (request.getTags() != null) {
            offer.setTags(normalizeTags(required("tags", request.getTags())));
        }
        if (newOwner != null) {
            offer.setOwner(newOwner);
        }
        return toResponse(offerRepository.save(offer));
    }

    public TutoringOfferPageResponse searchByTag(String tag, int page, int size) {
        String trimmedTag = Paging.requireTag(tag);
        return TutoringOfferPageResponse.from(
                Paging.fetch(page, size, pageable -> offerRepository.findDistinctByTag(trimmedTag, pageable))
                        .map(TutoringOfferService::toResponse));
    }

    /** Listings of one tutor. The owner must exist (404 otherwise); an owner without listings gives an empty page. */
    public TutoringOfferPageResponse findByOwnerId(Long ownerId, int page, int size) {
        Paging.requirePositiveId("ownerId", ownerId);
        if (!profileRepository.existsById(ownerId)) {
            throw new TutorProfileNotFoundException(ownerId);
        }
        return TutoringOfferPageResponse.from(
                Paging.fetch(page, size, pageable -> offerRepository.findByOwner_Id(ownerId, pageable))
                        .map(TutoringOfferService::toResponse));
    }

    private TutoringOffer getOffer(Long id) {
        Paging.requirePositiveId("id", id);
        return offerRepository.findById(id).orElseThrow(() -> new TutoringOfferNotFoundException(id));
    }

    private TutorProfile getOwner(Long ownerId) {
        Paging.requirePositiveId("ownerId", ownerId);
        return profileRepository.findById(ownerId).orElseThrow(() -> new TutorProfileNotFoundException(ownerId));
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
