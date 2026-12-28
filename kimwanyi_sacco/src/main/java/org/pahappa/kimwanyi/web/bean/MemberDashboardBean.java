package org.pahappa.kimwanyi.web.bean;

import org.pahappa.kimwanyi.domain.model.Transaction;
import org.pahappa.kimwanyi.infrastructure.Application;
import javax.faces.bean.ManagedBean;
import javax.faces.bean.ManagedProperty;
import javax.faces.bean.ViewScoped;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * Backs member dashboard and savings pages.
 * Provides filtered + paginated transaction statement.
 */
@ManagedBean(name = "memberDashboardBean")
@ViewScoped
public class MemberDashboardBean implements Serializable {

    private static final int PAGE_SIZE = 10;

    @ManagedProperty(value = "#{loginBean}")
    private LoginBean loginBean;

    /** Filter: empty = ALL, "DEPOSIT", "WITHDRAWAL" */
    private String typeFilter = "";

    /** Zero-based first row for the current page */
    private int firstRow = 0;

    /** Cached count for current filter */
    private Long totalCount = null;

    private Long memberId() {
        return loginBean.getCurrentUser().getUserId();
    }

    // ── Balance ───────────────────────────────────────────────────────────

    public BigDecimal getBalance() {
        return Application.get().savings().balanceOf(memberId());
    }

    // ── Full Statement (all rows, used on savings page header) ────────────

    /** Returns the 5 most-recent transactions for the dashboard overview. */
    public List<Transaction> getRecentStatement() {
        return Application.get().savings().transactions(memberId(), "", 0, 5);
    }

    // ── Filtered + Paginated Statement ────────────────────────────────────

    public List<Transaction> getStatement() {
        return Application.get().savings().transactions(memberId(), typeFilter, firstRow, PAGE_SIZE);
    }

    // ── Counts / Page Info ────────────────────────────────────────────────

    public long getTotalCount() {
        if (totalCount == null) {
            totalCount = Application.get().savings().countTransactions(memberId(), typeFilter);
        }
        return totalCount;
    }

    public int getCurrentPage() { return (firstRow / PAGE_SIZE) + 1; }

    public int getTotalPages() {
        return (int) Math.max(1, Math.ceil((double) getTotalCount() / PAGE_SIZE));
    }

    public boolean isFirstPage() { return firstRow == 0; }
    public boolean isLastPage()  { return getCurrentPage() >= getTotalPages(); }

    // ── Actions ───────────────────────────────────────────────────────────

    public void applyFilter() {
        firstRow   = 0;
        totalCount = null;
    }

    public void nextPage() {
        if (!isLastPage()) { firstRow += PAGE_SIZE; totalCount = null; }
    }

    public void prevPage() {
        if (!isFirstPage()) { firstRow = Math.max(0, firstRow - PAGE_SIZE); totalCount = null; }
    }

    // ── Getters / Setters ─────────────────────────────────────────────────

    public String getTypeFilter() { return typeFilter; }
    public void setTypeFilter(String typeFilter) { this.typeFilter = typeFilter; }
    public int getFirstRow() { return firstRow; }
    public void setLoginBean(LoginBean loginBean) { this.loginBean = loginBean; }
}
