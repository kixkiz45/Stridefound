package edu.pace.laf.repositories;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

import edu.pace.laf.entities.Report;
import edu.pace.laf.entities.ReportStatus;
import edu.pace.laf.matching.ReportSide;

// JpaSpecificationExecutor lets Browse combine filters using this same report table.
public interface ReportRepository extends JpaRepository<Report, Long>, JpaSpecificationExecutor<Report> {

    List<Report> findByOwnerIdOrderByCreatedAtDescIdDesc(Long ownerId);

    // Edit, withdraw and resolve use the same lock so two changes cannot overwrite each other.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Report r where r.id = :id")
    Optional<Report> findForChange(@Param("id") Long id);

    // Candidate lookup for matching: one side, one status, everyone except the given owner.
    List<Report> findBySideAndStatusAndOwnerIdNot(ReportSide side, ReportStatus status, Long ownerId);
}
