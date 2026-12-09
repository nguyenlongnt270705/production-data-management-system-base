package com.example.demo.repository;

import com.example.demo.entity.ApprovalRequest;
import com.example.demo.enums.ApprovalStatus;
import com.example.demo.enums.ProductionLine;
import com.example.demo.enums.Shift;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Optional;

@Repository
public interface ApprovalRequestRepository extends JpaRepository<ApprovalRequest, Long>,
        JpaSpecificationExecutor<ApprovalRequest> {

    /** Lấy yêu cầu kèm luôn các dòng giờ trong 1 query (JOIN FETCH). */
    @EntityGraph(attributePaths = "hours")
    Optional<ApprovalRequest> findWithHoursById(Long id);

    boolean existsByLineCodeAndProductionDateAndShiftAndStatus(
            ProductionLine lineCode, LocalDate productionDate, Shift shift, ApprovalStatus status);

    boolean existsByCreatedByAndStatus(String createdBy, ApprovalStatus status);
}
