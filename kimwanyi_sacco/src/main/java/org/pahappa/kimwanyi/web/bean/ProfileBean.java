package org.pahappa.kimwanyi.web.bean;

import org.pahappa.kimwanyi.domain.model.User;
import org.pahappa.kimwanyi.infrastructure.Application;
import javax.faces.bean.ManagedBean;
import javax.faces.bean.ManagedProperty;
import javax.faces.bean.ViewScoped;
import java.io.Serializable;

@ManagedBean(name = "profileBean")
@ViewScoped
public class ProfileBean implements Serializable {

    @ManagedProperty(value = "#{loginBean}")
    private LoginBean loginBean;

    // Profile fields — null means "not yet loaded"
    private String fullName;
    private String phoneNumber;
    private String email;
    private boolean loaded = false;

    // Password change fields
    private String currentPassword;
    private String newPassword;
    private String confirmNewPassword;

    /** Loads from the database on first access. */
    private void ensureLoaded() {
        if (!loaded) {
            User user = user();
            fullName = user.getFullName();
            phoneNumber = user.getPhoneNumber();
            email = user.getEmail();
            loaded = true;
        }
    }

    public String saveProfile() {
        Messages.attempt(() -> Application.get().accounts()
                .updateOwnProfile(userId(), fullName, phoneNumber, email), "Profile updated successfully.");
        return null;
    }

    public String changePassword() {
        if (newPassword == null || !newPassword.equals(confirmNewPassword)) {
            Messages.error("New passwords do not match.");
            return null;
        }
        if (Messages.attempt(() -> Application.get().accounts()
                .changeOwnPassword(userId(), currentPassword, newPassword), "Password changed successfully.")) {
            currentPassword = null;
            newPassword = null;
            confirmNewPassword = null;
        }
        return null;
    }

    private Long userId() {
        return loginBean.getCurrentUser().getUserId();
    }

    private User user() {
        return Application.get().accounts().findUser(userId());
    }

    // Read-only details
    public String getMembershipNumber() { return user().getMembershipNumber(); }
    public String getNationalId() { return user().getNationalId(); }
    public String getStatus() { return user().getStatus().name(); }

    // Getters & Setters
    public String getFullName()        { ensureLoaded(); return fullName; }
    public void setFullName(String v)  { this.fullName = v; }

    public String getPhoneNumber()        { ensureLoaded(); return phoneNumber; }
    public void setPhoneNumber(String v)  { this.phoneNumber = v; }

    public String getEmail()        { ensureLoaded(); return email; }
    public void setEmail(String v)  { this.email = v; }

    public String getCurrentPassword()        { return currentPassword; }
    public void setCurrentPassword(String v)  { this.currentPassword = v; }

    public String getNewPassword()        { return newPassword; }
    public void setNewPassword(String v)  { this.newPassword = v; }

    public String getConfirmNewPassword()        { return confirmNewPassword; }
    public void setConfirmNewPassword(String v)  { this.confirmNewPassword = v; }

    public void setLoginBean(LoginBean loginBean) { this.loginBean = loginBean; }
}
