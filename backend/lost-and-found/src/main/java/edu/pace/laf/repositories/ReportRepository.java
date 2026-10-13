package edu.pace.laf.repositories;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import edu.pace.laf.entities.Report;

public interface ReportRepository extends JpaRepository<Report, Long> {

    List<Report> findByOwnerIdOrderByCreatedAtDescIdDesc(Long ownerId);
}
