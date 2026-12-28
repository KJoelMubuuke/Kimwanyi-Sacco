package org.pahappa.kimwanyi.web.bean;

import org.pahappa.kimwanyi.domain.model.Loan;
import org.pahappa.kimwanyi.domain.model.LoanApplication;
import org.pahappa.kimwanyi.infrastructure.Application;
import javax.faces.bean.ManagedBean;
import javax.faces.bean.ManagedProperty;
import javax.faces.bean.ViewScoped;
import java.io.Serializable;
import java.util.List;

@ManagedBean(name = "adminLoansBean")
@ViewScoped
public class AdminLoansBean implements Serializable {

    @ManagedProperty(value = "#{loginBean}")
    private LoginBean loginBean;

    private String rejectionReason;
    // Used to hold selected application id for rejection
    private Long selectedApplicationId;

    public List<LoanApplication> getPendingApplications() {
        return Application.get().loans().pendingApplications();
    }

    public List<Loan> getAllLoans() {
        return Application.get().loans().allLoans();
    }

    public String approve(Long applicationId) {
        Messages.attempt(() -> Application.get().loans().approve(applicationId, adminId()),
                "Loan application approved.");
        return null;
    }

    public String reject() {
        if (Messages.attempt(() -> Application.get().loans()
                .reject(selectedApplicationId, adminId(), rejectionReason), "Loan application rejected.")) {
            rejectionReason = null;
            selectedApplicationId = null;
        }
        return null;
    }

    private Long adminId() {
        return loginBean.getCurrentUser().getUserId();
    }

    // Getters & Setters
    public String getRejectionReason() { return rejectionReason; }
    public void setRejectionReason(String rejectionReason) { this.rejectionReason = rejectionReason; }

    public Long getSelectedApplicationId() { return selectedApplicationId; }
    public void setSelectedApplicationId(Long selectedApplicationId) { this.selectedApplicationId = selectedApplicationId; }

    public void setLoginBean(LoginBean loginBean) { this.loginBean = loginBean; }
}
