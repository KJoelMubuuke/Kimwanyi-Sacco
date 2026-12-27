package org.pahappa.kimwanyi.bean;

import org.pahappa.kimwanyi.dao.SystemLogDAO;
import org.pahappa.kimwanyi.model.SystemLog;

import javax.faces.bean.ManagedBean;
import javax.faces.bean.ViewScoped;
import java.io.Serializable;
import java.util.List;

/**
 * Backs the interactive System Logs dashboard.
 * Supports combined filtering (severity + actor type + search query)
 * with server-side pagination — only PAGE_SIZE rows are fetched at a time.
 */
@ManagedBean(name = "systemLogsBean")
@ViewScoped
public class SystemLogsBean implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final int PAGE_SIZE = 15;

    private transient SystemLogDAO systemLogDAO;

    // Filters
    private String filterSeverity  = "ALL";
    private String filterActorType = "ALL";
    private String searchQuery     = "";

    // Pagination
    private int firstRow = 0;
    private Long totalCount = null;

    // Summary stats (computed from the full count, not the current page only)
    private long totalLogs;
    private long errorLogs;
    private long successLogs;

    public SystemLogsBean() {
        systemLogDAO = new SystemLogDAO();
        refreshStats();
    }

    // ── Data ─────────────────────────────────────────────────────────────

    /** Current page of logs for the table. */
    public List<SystemLog> getLogs() {
        if (systemLogDAO == null) systemLogDAO = new SystemLogDAO();
        return systemLogDAO.findFilteredLogsPaginated(filterSeverity, filterActorType, searchQuery, firstRow, PAGE_SIZE);
    }

    // ── Actions ───────────────────────────────────────────────────────────

    /** Re-apply filters and reset to page 1. */
    public void filterLogs() {
        firstRow = 0;
        totalCount = null;
        refreshStats();
    }

    public void clearFilters() {
        filterSeverity  = "ALL";
        filterActorType = "ALL";
        searchQuery     = "";
        filterLogs();
    }

    public void nextPage() {
        if (!isLastPage()) {
            firstRow += PAGE_SIZE;
            totalCount = null;
        }
    }

    public void prevPage() {
        if (!isFirstPage()) {
            firstRow = Math.max(0, firstRow - PAGE_SIZE);
            totalCount = null;
        }
    }

    // ── Page Info ─────────────────────────────────────────────────────────

    public long getTotalCount() {
        if (totalCount == null) {
            if (systemLogDAO == null) systemLogDAO = new SystemLogDAO();
            totalCount = systemLogDAO.countFilteredLogs(filterSeverity, filterActorType, searchQuery);
        }
        return totalCount;
    }

    public int getCurrentPage() { return (firstRow / PAGE_SIZE) + 1; }

    public int getTotalPages() { return (int) Math.max(1, Math.ceil((double) getTotalCount() / PAGE_SIZE)); }

    public boolean isFirstPage() { return firstRow == 0; }

    public boolean isLastPage() { return getCurrentPage() >= getTotalPages(); }

    // ── Private Helpers ───────────────────────────────────────────────────

    private void refreshStats() {
        if (systemLogDAO == null) systemLogDAO = new SystemLogDAO();
        totalLogs    = systemLogDAO.countFilteredLogs("ALL", "ALL", "");
        errorLogs    = systemLogDAO.countFilteredLogs("FAILED", "ALL", "");
        successLogs  = systemLogDAO.countFilteredLogs("SUCCESSFUL", "ALL", "");
    }

    // ── Getters & Setters ─────────────────────────────────────────────────

    public String getFilterSeverity()  { return filterSeverity; }
    public void setFilterSeverity(String s) { this.filterSeverity = s; }

    public String getFilterActorType() { return filterActorType; }
    public void setFilterActorType(String s) { this.filterActorType = s; }

    public String getSearchQuery() { return searchQuery; }
    public void setSearchQuery(String s) { this.searchQuery = s; }

    public long getTotalLogs()   { return totalLogs; }
    public long getErrorLogs()   { return errorLogs; }
    public long getSuccessLogs() { return successLogs; }
    public long getInfoLogs()    { return Math.max(0, totalLogs - errorLogs - successLogs); }

    public int getFirstRow() { return firstRow; }
}
