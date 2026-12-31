package com.portfolio.baggage.recovery.domain;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlanRepository extends JpaRepository<RecoveryPlan, Long> {

    Optional<RecoveryPlan> findFirstByCaseIdAndStatusOrderByIdDesc(Long caseId, PlanStatus status);

    List<RecoveryPlan> findByCaseIdAndStatus(Long caseId, PlanStatus status);

    List<RecoveryPlan> findByCaseIdOrderByIdDesc(Long caseId);

    default Optional<RecoveryPlan> pendingPlan(Long caseId) {
        return findFirstByCaseIdAndStatusOrderByIdDesc(caseId, PlanStatus.PENDING_APPROVAL);
    }
}
