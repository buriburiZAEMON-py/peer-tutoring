package edu.sst.peertutoringexchange.repository;

import edu.sst.peertutoringexchange.entity.TutoringOffer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Paged {@code findAll(Pageable)} is inherited from {@link JpaRepository}. */
public interface TutoringOfferRepository extends JpaRepository<TutoringOffer, Long> {

    /** Listings carrying the complete tag, compared without regard to case; each listing counted and returned once. */
    @Query(value = """
            select distinct o from TutoringOffer o join o.tags t
            where lower(t) = lower(:tag)
            """,
            countQuery = """
            select count(distinct o) from TutoringOffer o join o.tags t
            where lower(t) = lower(:tag)
            """)
    Page<TutoringOffer> findDistinctByTag(@Param("tag") String tag, Pageable pageable);

    /** Listings owned by the given tutor profile (derived from the {@code owner} relationship). */
    Page<TutoringOffer> findByOwner_Id(Long ownerId, Pageable pageable);
}
