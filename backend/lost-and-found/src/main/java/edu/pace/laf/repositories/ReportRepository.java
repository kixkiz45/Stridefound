package edu.pace.laf.repositories;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import edu.pace.laf.entities.Report;

// JpaSpecificationExecutor lets Browse combine filters using this same report table.
public interface ReportRepository extends JpaRepository<Report, Long>, JpaSpecificationExecutor<Report> {

    List<Report> findByOwnerIdOrderByCreatedAtDescIdDesc(Long ownerId);
}
