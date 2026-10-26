package edu.pace.laf.repositories;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import edu.pace.laf.entities.Report;
import edu.pace.laf.entities.ReportStatus;
import edu.pace.laf.matching.ReportSide;

// JpaSpecificationExecutor lets Browse combine filters using this same report table.
public interface ReportRepository extends JpaRepository<Report, Long>, JpaSpecificationExecutor<Report> {

    List<Report> findByOwnerIdOrderByCreatedAtDescIdDesc(Long ownerId);

    // Candidate lookup for matching: one side, one status, everyone except the given owner.
    List<Report> findBySideAndStatusAndOwnerIdNot(ReportSide side, ReportStatus status, Long ownerId);
}
