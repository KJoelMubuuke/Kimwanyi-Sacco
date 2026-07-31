package org.pahappa.kimwanyi.bean;

import org.pahappa.kimwanyi.dao.SystemLogDAO;
import org.pahappa.kimwanyi.model.SystemLog;

import javax.faces.bean.ManagedBean;
import javax.faces.bean.ViewScoped;
import java.io.Serializable;
import java.util.List;

/**
 * Backs the interactive System Logs dashboard.
 */
@ManagedBean(name = "systemLogsBean")
@ViewScoped
public class SystemLogsBean implements Serializable {

    private static final long serialVersionUID = 1L;
    private transient SystemLogDAO systemLogDAO;

    private List<SystemLog> logs;

    // Filters
    private String filterSeverity = "ALL";
    private String filterActorType = "ALL";
    private String searchQuery = "";

    // Stats for timeline/summary
    private int totalLogs;
    private int errorLogs;
    private int successLogs;
    private int infoLogs;

    public SystemLogsBean() {
        systemLogDAO = new SystemLogDAO();
        filterLogs();
    }

    public void filterLogs() {
        if (systemLogDAO == null) {
            systemLogDAO = new SystemLogDAO();
        }
        logs = systemLogDAO.findFilteredLogs(filterSeverity, filterActorType, searchQuery);
        calculateStats();
    }

    public void clearFilters() {
        filterSeverity = "ALL";
        filterActorType = "ALL";
        searchQuery = "";
        filterLogs();
    }

    private void calculateStats() {
        totalLogs = logs.size();
        errorLogs = 0;
        successLogs = 0;
        infoLogs = 0;

        for (SystemLog log : logs) {
            if ("FAILED".equals(log.getStatus())) {
                errorLogs++;
            } else if ("SUCCESSFUL".equals(log.getStatus())) {
                successLogs++;
            } else {
                infoLogs++;
            }
        }
    }

    // --- Getters & Setters ---

    public List<SystemLog> getLogs() {
        return logs;
    }

    public String getFilterSeverity() {
        return filterSeverity;
    }

    public void setFilterSeverity(String filterSeverity) {
        this.filterSeverity = filterSeverity;
    }

    public String getFilterActorType() {
        return filterActorType;
    }

    public void setFilterActorType(String filterActorType) {
        this.filterActorType = filterActorType;
    }

    public String getSearchQuery() {
        return searchQuery;
    }

    public void setSearchQuery(String searchQuery) {
        this.searchQuery = searchQuery;
    }

    public int getTotalLogs() {
        return totalLogs;
    }

    public int getErrorLogs() {
        return errorLogs;
    }

    public int getSuccessLogs() {
        return successLogs;
    }

    public int getInfoLogs() {
        return infoLogs;
    }

    // For backwards compatibility if any other view uses this
    public List<SystemLog> getAllLogs() {
        if (systemLogDAO == null) systemLogDAO = new SystemLogDAO();
        return systemLogDAO.findAll();
    }
}
