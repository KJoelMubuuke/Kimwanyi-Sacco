package org.pahappa.kimwanyi.web;

import org.pahappa.kimwanyi.bean.LoginBean;
import org.pahappa.kimwanyi.dao.TransactionDAO;
import org.pahappa.kimwanyi.dao.UserDAO;
import org.pahappa.kimwanyi.dto.AuthResult;
import org.pahappa.kimwanyi.model.Transaction;
import org.pahappa.kimwanyi.model.User;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import javax.servlet.*;
import java.io.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Streams a CSV account statement for the currently logged-in member.
 * URL:  /member/statement.csv
 * Auth: secured by AuthFilter (same /member/* pattern) – only MEMBER role reaches here.
 */
@WebServlet("/member/statement.csv")
public class StatementExportServlet extends HttpServlet {

    private static final DateTimeFormatter FILE_FMT =
            DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    private final TransactionDAO transactionDAO = new TransactionDAO();
    private final UserDAO        userDAO        = new UserDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        // ── Resolve currently logged-in member ────────────────────────────
        HttpSession session = req.getSession(false);
        if (session == null) {
            resp.sendRedirect(req.getContextPath() + "/login.xhtml");
            return;
        }

        Object loginBeanObj = session.getAttribute("loginBean");
        if (!(loginBeanObj instanceof LoginBean)) {
            resp.sendRedirect(req.getContextPath() + "/login.xhtml");
            return;
        }

        AuthResult currentUser = ((LoginBean) loginBeanObj).getCurrentUser();
        if (currentUser == null || currentUser.getRole() != AuthResult.Role.MEMBER) {
            resp.sendRedirect(req.getContextPath() + "/login.xhtml");
            return;
        }

        // Fetch full User entity for membership number / full name
        User user = userDAO.findById(currentUser.getUserId());
        if (user == null) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND, "User not found.");
            return;
        }

        // ── Fetch ALL transactions for export (no page limit) ─────────────
        List<Transaction> allTxns = transactionDAO.findFiltered(
                "", 0, Integer.MAX_VALUE, user.getId());

        // ── Build filename ────────────────────────────────────────────────
        String fileName = "statement_" +
                (user.getMembershipNumber() != null ? user.getMembershipNumber() + "_" : "") +
                FILE_FMT.format(LocalDateTime.now()) + ".csv";

        // ── Write response ────────────────────────────────────────────────
        resp.setContentType("text/csv; charset=UTF-8");
        resp.setHeader("Content-Disposition", "attachment; filename=\"" + fileName + "\"");
        resp.setCharacterEncoding("UTF-8");

        // BOM for Excel to handle UTF-8 correctly
        OutputStream os = resp.getOutputStream();
        os.write(0xEF);
        os.write(0xBB);
        os.write(0xBF);

        try (PrintWriter pw = new PrintWriter(new OutputStreamWriter(os, "UTF-8"))) {

            // ── Header block ──────────────────────────────────────────────
            pw.println("Kimwanyi Savings and Credit Co-operative Society");
            pw.println("Account Statement");
            pw.println();
            pw.println("Member Name:," + csvEscape(user.getFullName()));
            pw.println("Membership No.:," + csvEscape(
                    user.getMembershipNumber() != null ? user.getMembershipNumber() : "N/A"));
            pw.println("Phone:," + csvEscape(
                    user.getPhoneNumber() != null ? user.getPhoneNumber() : "N/A"));
            pw.println("Generated On:," + csvEscape(LocalDateTime.now()
                    .format(DateTimeFormatter.ofPattern("dd-MMM-yyyy HH:mm:ss"))));
            pw.println();

            // ── Column headers ────────────────────────────────────────────
            pw.println("Date,Type,Amount (UGX),Balance After (UGX),Description");

            // ── Data rows ─────────────────────────────────────────────────
            BigDecimal totalDeposits    = BigDecimal.ZERO;
            BigDecimal totalWithdrawals = BigDecimal.ZERO;

            for (Transaction txn : allTxns) {
                pw.println(
                    csvEscape(txn.getCreatedAtDisplay())                               + "," +
                    csvEscape(txn.getType())                                            + "," +
                    formatAmount(txn.getAmount())                                       + "," +
                    formatAmount(txn.getBalanceAfter())                                 + "," +
                    csvEscape(txn.getDescription() != null ? txn.getDescription() : "")
                );

                if ("DEPOSIT".equals(txn.getType())) {
                    totalDeposits = totalDeposits.add(txn.getAmount());
                } else if ("WITHDRAWAL".equals(txn.getType())) {
                    totalWithdrawals = totalWithdrawals.add(txn.getAmount());
                }
            }

            // ── Summary footer ────────────────────────────────────────────
            pw.println();
            pw.println("SUMMARY");
            pw.println("Total Deposits (UGX):,"   + formatAmount(totalDeposits));
            pw.println("Total Withdrawals (UGX):," + formatAmount(totalWithdrawals));
            pw.println("Net (UGX):,"               + formatAmount(totalDeposits.subtract(totalWithdrawals)));
            pw.println("Total Transactions:,"      + allTxns.size());
            pw.println();
            pw.println("--- End of Statement ---");
            pw.flush();
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    /** Wrap value in quotes, escape embedded quotes per RFC 4180. */
    private static String csvEscape(String value) {
        if (value == null) return "\"\"";
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    private static String formatAmount(BigDecimal amount) {
        if (amount == null) return "0.00";
        return String.format("%,.2f", amount);
    }
}
