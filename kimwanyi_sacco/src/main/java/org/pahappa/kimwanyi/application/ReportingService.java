package org.pahappa.kimwanyi.application;

import org.pahappa.kimwanyi.domain.model.SystemLog;
import org.pahappa.kimwanyi.domain.port.AuditTrail;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/** Read-only figures and audit logs for administrators. */
public class ReportingService {

    private final UnitOfWork unitOfWork;
    private final DashboardQueries dashboard;
    private final AuditTrail audit;
    private final Clock clock;

    public ReportingService(UnitOfWork unitOfWork, DashboardQueries dashboard, AuditTrail audit, Clock clock) {
        this.unitOfWork = unitOfWork;
        this.dashboard = dashboard;
        this.audit = audit;
        this.clock = clock;
    }

    public DashboardSummary dashboard() {
        return unitOfWork.run(() -> dashboard.summary(LocalDate.now(clock).atStartOfDay()));
    }

    public List<SystemLog> logs(String status, String actorType, String search, int first, int limit) {
        return unitOfWork.run(() -> audit.find(status, actorType, search, first, limit));
    }

    public long countLogs(String status, String actorType, String search) {
        return unitOfWork.run(() -> audit.count(status, actorType, search));
    }
}
