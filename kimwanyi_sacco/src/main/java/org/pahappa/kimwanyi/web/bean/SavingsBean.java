package org.pahappa.kimwanyi.web.bean;

import org.pahappa.kimwanyi.infrastructure.Application;
import javax.faces.bean.ManagedBean;
import javax.faces.bean.ManagedProperty;
import javax.faces.bean.ViewScoped;
import java.io.Serializable;
import java.math.BigDecimal;

@ManagedBean(name = "savingsBean")
@ViewScoped
public class SavingsBean implements Serializable {

    @ManagedProperty(value = "#{loginBean}")
    private LoginBean loginBean;

    private BigDecimal depositAmount;
    private String depositDescription;

    private BigDecimal withdrawAmount;
    private String withdrawDescription;

    public String deposit() {
        if (Messages.attempt(() -> Application.get().savings().deposit(memberId(), depositAmount, depositDescription),
                "Deposit of UGX " + depositAmount + " successful.")) {
            depositAmount = null;
            depositDescription = null;
        }
        return null;
    }

    public String withdraw() {
        if (Messages.attempt(() -> Application.get().savings().withdraw(memberId(), withdrawAmount, withdrawDescription),
                "Withdrawal of UGX " + withdrawAmount + " successful.")) {
            withdrawAmount = null;
            withdrawDescription = null;
        }
        return null;
    }

    private Long memberId() {
        return loginBean.getCurrentUser().getUserId();
    }

    // Getters & Setters
    public BigDecimal getDepositAmount() { return depositAmount; }
    public void setDepositAmount(BigDecimal depositAmount) { this.depositAmount = depositAmount; }

    public String getDepositDescription() { return depositDescription; }
    public void setDepositDescription(String depositDescription) { this.depositDescription = depositDescription; }

    public BigDecimal getWithdrawAmount() { return withdrawAmount; }
    public void setWithdrawAmount(BigDecimal withdrawAmount) { this.withdrawAmount = withdrawAmount; }

    public String getWithdrawDescription() { return withdrawDescription; }
    public void setWithdrawDescription(String withdrawDescription) { this.withdrawDescription = withdrawDescription; }

    public void setLoginBean(LoginBean loginBean) { this.loginBean = loginBean; }
}
