package org.pahappa.kimwanyi.web.bean;

import org.pahappa.kimwanyi.infrastructure.Application;
import javax.faces.bean.ManagedBean;
import javax.faces.bean.ManagedProperty;
import javax.faces.bean.ViewScoped;
import java.io.Serializable;

/**
 * Backs the Admin "My Profile" page.
 * Lets admins view their account info and change their password.
 */
@ManagedBean(name = "adminProfileBean")
@ViewScoped
public class AdminProfileBean implements Serializable {

    @ManagedProperty(value = "#{loginBean}")
    private LoginBean loginBean;

    // Password change fields
    private String currentPassword;
    private String newPassword;
    private String confirmNewPassword;

    /** Read-only — admin's display name from session. */
    public String getDisplayName() {
        return loginBean.getCurrentUser() != null
                ? loginBean.getCurrentUser().getDisplayName()
                : "";
    }

    public String getUsername() {
        return Application.get().accounts().findUser(loginBean.getCurrentUser().getUserId()).getUsername();
    }

    public String changePassword() {
        if (newPassword == null || !newPassword.equals(confirmNewPassword)) {
            Messages.error("New passwords do not match.");
            return null;
        }
        if (Messages.attempt(() -> Application.get().accounts().changeOwnPassword(
                loginBean.getCurrentUser().getUserId(), currentPassword, newPassword),
                "Password changed successfully.")) {
            currentPassword = null;
            newPassword = null;
            confirmNewPassword = null;
        }
        return null;
    }

    // Getters & Setters
    public String getCurrentPassword()       { return currentPassword; }
    public void setCurrentPassword(String v) { this.currentPassword = v; }

    public String getNewPassword()       { return newPassword; }
    public void setNewPassword(String v) { this.newPassword = v; }

    public String getConfirmNewPassword()       { return confirmNewPassword; }
    public void setConfirmNewPassword(String v) { this.confirmNewPassword = v; }

    public void setLoginBean(LoginBean loginBean) { this.loginBean = loginBean; }
}
