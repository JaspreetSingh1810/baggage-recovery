package com.portfolio.baggage.recovery.domain;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CaseRepository extends JpaRepository<MishandledCase, Long> {

    boolean existsByTagNumberAndMissedFlightNo(String tagNumber, String missedFlightNo);

    List<MishandledCase> findAllByOrderByIdDesc();
}
