package org.pahappa.kimwanyi.application;

import java.time.LocalDateTime;

public interface DashboardQueries {

    /** Totals are calculated by the database, so this stays fast as records grow. */
    DashboardSummary summary(LocalDateTime startOfToday);
}
