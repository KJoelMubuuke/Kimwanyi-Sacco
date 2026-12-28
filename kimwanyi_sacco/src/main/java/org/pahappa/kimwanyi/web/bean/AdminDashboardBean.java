package org.pahappa.kimwanyi.web.bean;

import org.pahappa.kimwanyi.application.DashboardSummary;
import org.pahappa.kimwanyi.domain.model.SystemLog;
import org.pahappa.kimwanyi.infrastructure.Application;
import javax.faces.bean.ManagedBean;
import javax.faces.bean.RequestScoped;
import java.util.List;

@ManagedBean(name = "adminDashboardBean")
@RequestScoped
public class AdminDashboardBean {

    public DashboardSummary getSummary() {
        return Application.get().reports().dashboard();
    }

    /** Returns the 10 most recent audit log entries for the dashboard panel. */
    public List<SystemLog> getRecentLogs() {
        return Application.get().reports().logs("ALL", "ALL", "", 0, 10);
    }
}
