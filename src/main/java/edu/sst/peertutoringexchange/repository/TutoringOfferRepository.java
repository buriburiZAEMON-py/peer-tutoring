package edu.sst.peertutoringexchange.repository;

import edu.sst.peertutoringexchange.entity.TutoringOffer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TutoringOfferRepository extends JpaRepository<TutoringOffer, Long> {

    /** Listings carrying the complete tag, compared without regard to case; each listing returned once. */
    @Query("""
            select distinct o from TutoringOffer o join o.tags t
            where lower(t) = lower(:tag)
            order by o.id
            """)
    List<TutoringOffer> findDistinctByTag(@Param("tag") String tag);

    /** Listings owned by the given tutor profile (derived from the {@code owner} relationship). */
    List<TutoringOffer> findByOwner_Id(Long ownerId);
}
