package com.shiftswap.repository;

import com.shiftswap.entity.OfferStatus;
import com.shiftswap.entity.ShiftOffer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShiftOfferRepository extends JpaRepository<ShiftOffer, Long> {

    @EntityGraph(attributePaths = {"shift", "offeredBy"})
    Page<ShiftOffer> findByStatus(OfferStatus status, Pageable pageable);

    boolean existsByShiftIdAndStatus(Long shiftId, OfferStatus status);
}
