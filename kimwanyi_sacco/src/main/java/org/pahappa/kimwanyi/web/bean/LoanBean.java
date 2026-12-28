package org.pahappa.kimwanyi.web.bean;

import org.pahappa.kimwanyi.domain.model.Loan;
import org.pahappa.kimwanyi.domain.model.LoanApplication;
import org.pahappa.kimwanyi.infrastructure.Application;
import javax.faces.bean.ManagedBean;
import javax.faces.bean.ManagedProperty;
import javax.faces.bean.ViewScoped;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

@ManagedBean(name = "loanBean")
@ViewScoped
public class LoanBean implements Serializable {

    @ManagedProperty(value = "#{loginBean}")
    private LoginBean loginBean;

    private BigDecimal requestedAmount;
    private String reason;
    private BigDecimal repayAmount;

    public String applyForLoan() {
        if (Messages.attempt(() -> Application.get().loans().apply(memberId(), requestedAmount, reason),
                "Loan application submitted successfully. Awaiting admin review.")) {
            requestedAmount = null;
            reason = null;
        }
        return null;
    }

    public String repayLoan() {
        if (Messages.attempt(() -> Application.get().loans().repay(memberId(), repayAmount),
                "Repayment of UGX " + repayAmount + " recorded.")) {
            repayAmount = null;
        }
        return null;
    }

    public List<LoanApplication> getMyApplications() {
        return Application.get().loans().applicationsOf(memberId());
    }

    public Loan getMyActiveLoan() {
        return Application.get().loans().activeLoanOf(memberId());
    }

    private Long memberId() {
        return loginBean.getCurrentUser().getUserId();
    }

    // Getters & Setters
    public BigDecimal getRequestedAmount() { return requestedAmount; }
    public void setRequestedAmount(BigDecimal requestedAmount) { this.requestedAmount = requestedAmount; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public BigDecimal getRepayAmount() { return repayAmount; }
    public void setRepayAmount(BigDecimal repayAmount) { this.repayAmount = repayAmount; }

    public void setLoginBean(LoginBean loginBean) { this.loginBean = loginBean; }
}
