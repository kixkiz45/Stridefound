package edu.pace.laf.matching;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import edu.pace.laf.entities.Report;
import edu.pace.laf.entities.ReportStatus;
import edu.pace.laf.repositories.ReportRepository;
import lombok.RequiredArgsConstructor;

/**
 * Feeds saved lost and found reports to the matching engine. Contact details are deliberately not copied
 * into {@link MatchableReport}.
 */
@Component
@RequiredArgsConstructor
public class ReportMatchCandidateSource implements MatchCandidateSource {

    private final ReportRepository reportRepository;

    @Override
    @Transactional(readOnly = true)
    public Optional<MatchableReport> findReport(Long reportId) {
        return reportRepository.findById(reportId).map(ReportMatchCandidateSource::toMatchable);
    }

    @Override
    @Transactional(readOnly = true)
    public List<MatchableReport> findActiveCandidates(ReportSide side, Long excludedOwnerId) {
        return reportRepository.findBySideAndStatusAndOwnerIdNot(side, ReportStatus.ACTIVE, excludedOwnerId)
                .stream()
                .map(ReportMatchCandidateSource::toMatchable)
                .toList();
    }

    private static MatchableReport toMatchable(Report report) {
        return new MatchableReport(report.getId(), report.getOwner().getId(), report.getSide(),
                report.getStatus() == ReportStatus.ACTIVE, report.getItemName(), report.getCategory(),
                report.getColor(), report.getDescription(), report.getEventDate(), report.getCampus(),
                report.getPlace());
    }
}
