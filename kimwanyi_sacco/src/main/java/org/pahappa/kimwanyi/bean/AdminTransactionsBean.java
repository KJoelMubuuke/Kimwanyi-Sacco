package org.pahappa.kimwanyi.bean;

import org.pahappa.kimwanyi.dao.TransactionDAO;
import org.pahappa.kimwanyi.model.Transaction;

import javax.faces.bean.ManagedBean;
import javax.faces.bean.ViewScoped;
import java.io.Serializable;
import java.util.List;

/**
 * Backs the Admin Transactions page.
 * Supports filtering by transaction type (DEPOSIT / WITHDRAWAL / ALL)
 * and server-side pagination (10 rows per page).
 */
@ManagedBean(name = "adminTransactionsBean")
@ViewScoped
public class AdminTransactionsBean implements Serializable {

    private static final int PAGE_SIZE = 10;

    private final TransactionDAO transactionDAO = new TransactionDAO();

    /** Currently selected type filter — empty string means "ALL" */
    private String typeFilter = "";

    /** Zero-based index of the first row on the current page */
    private int firstRow = 0;

    /** Cached total count for current filter (lazy-loaded) */
    private Long totalCount = null;

    // ── Data ───────────────────────────────────────────────────────────────

    /** The page of transactions to display in the table. */
    public List<Transaction> getFilteredTransactions() {
        return transactionDAO.findFiltered(typeFilter, firstRow, PAGE_SIZE);
    }

    // ── Counts & Page Info ─────────────────────────────────────────────────

    public long getTotalCount() {
        if (totalCount == null) {
            totalCount = transactionDAO.countFiltered(typeFilter);
        }
        return totalCount;
    }

    public int getCurrentPage() {
        return (firstRow / PAGE_SIZE) + 1;
    }

    public int getTotalPages() {
        return (int) Math.max(1, Math.ceil((double) getTotalCount() / PAGE_SIZE));
    }

    public boolean isFirstPage() { return firstRow == 0; }

    public boolean isLastPage() { return getCurrentPage() >= getTotalPages(); }

    // ── Actions ────────────────────────────────────────────────────────────

    /** Called when the dropdown changes — resets to page 1. */
    public void applyFilter() {
        firstRow = 0;
        totalCount = null; // invalidate cache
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

    // ── Getters / Setters ──────────────────────────────────────────────────

    public String getTypeFilter() { return typeFilter; }
    public void setTypeFilter(String typeFilter) { this.typeFilter = typeFilter; }
    public int getFirstRow() { return firstRow; }
}
