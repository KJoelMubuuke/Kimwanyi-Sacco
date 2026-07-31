package org.pahappa.kimwanyi.bean;

import org.mindrot.jbcrypt.BCrypt;
import org.pahappa.kimwanyi.dao.UserDAO;
import org.pahappa.kimwanyi.model.User;
import org.pahappa.kimwanyi.service.AuditLogService;
import org.pahappa.kimwanyi.service.EmailService;

import javax.faces.application.FacesMessage;
import javax.faces.bean.ManagedBean;
import javax.faces.bean.ViewScoped;
import javax.faces.context.FacesContext;
import java.io.Serializable;
import java.util.UUID;

@ManagedBean(name = "forgotPasswordBean")
@ViewScoped
public class ForgotPasswordBean implements Serializable {

    private final UserDAO userDAO = new UserDAO();

    // Step 1 – identify the member
    private String identifier; // email, national ID, or membership number
    private boolean tokenSent = false;

    // Step 2 – verify token & set new password
    private String token;
    private String newPassword;
    private String confirmPassword;

    // Transient server-side token (lives only for this view scope)
    private String generatedToken;
    private Long targetUserId;

    public String requestReset() {
        if (identifier == null || identifier.isBlank()) {
            msg(FacesMessage.SEVERITY_ERROR, "Please enter your email, national ID or membership number.");
            return null;
        }

        User user = resolveUser(identifier.trim());

        if (user == null || !"ROLE_MEMBER".equals(user.getRole())) {
            // Generic message – don't reveal whether account exists
            msg(FacesMessage.SEVERITY_INFO,
                "If that account exists, a reset code has been sent to the registered email.");
            tokenSent = true;
            return null;
        }

        if (!"ACTIVE".equals(user.getStatus())) {
            msg(FacesMessage.SEVERITY_ERROR, "Your account is deactivated. Please contact the SACCO office.");
            return null;
        }

        if (user.getEmail() == null || user.getEmail().isBlank()) {
            msg(FacesMessage.SEVERITY_ERROR,
                "No email address is registered for this account. Please visit the SACCO office.");
            return null;
        }

        // Generate a 6-digit numeric token
        generatedToken = String.valueOf(100000 + (int)(Math.random() * 900000));
        System.out.println("==================================================");
        System.out.println("PASSWORD RESET CODE GENERATED: " + generatedToken);
        System.out.println("==================================================");
        targetUserId  = user.getId();

        String body = "<p>Hello <strong>" + esc(user.getFullName()) + "</strong>,</p>" +
            "<p>Your Kimwanyi SACCO password reset code is:</p>" +
            "<h2 style=\"letter-spacing:6px;\">" + generatedToken + "</h2>" +
            "<p>Enter this code on the reset page within 10 minutes.</p>" +
            "<p>If you did not request this, please ignore this email.</p>" +
            "<br/><p style=\"color:#888;\">Kimwanyi SACCO – Member Portal</p>";

        EmailService.sendEmail(user.getEmail(), "Password Reset Code – Kimwanyi SACCO", body);
        AuditLogService.log("Password Reset Requested", user.getFullName(), user.getFullName(), "M", "INFO");

        tokenSent = true;
        msg(FacesMessage.SEVERITY_INFO,
            "A reset code has been sent to the email on your account. Check your inbox.");
        return null;
    }

    public String confirmReset() {
        if (generatedToken == null || targetUserId == null) {
            msg(FacesMessage.SEVERITY_ERROR, "Session expired. Please start over.");
            tokenSent = false;
            return null;
        }
        if (token == null || !token.trim().equals(generatedToken)) {
            msg(FacesMessage.SEVERITY_ERROR, "Invalid or expired code. Please try again.");
            return null;
        }
        if (newPassword == null || !newPassword.matches("(?=.*[A-Za-z])(?=.*[0-9]).{8,}")) {
            msg(FacesMessage.SEVERITY_ERROR,
                "Password must be at least 8 characters and contain letters and numbers.");
            return null;
        }
        if (!newPassword.equals(confirmPassword)) {
            msg(FacesMessage.SEVERITY_ERROR, "Passwords do not match.");
            return null;
        }

        User user = userDAO.findById(targetUserId);
        if (user == null || !"ROLE_MEMBER".equals(user.getRole())) {
            msg(FacesMessage.SEVERITY_ERROR, "Account not found.");
            return null;
        }

        user.setPasswordHash(BCrypt.hashpw(newPassword, BCrypt.gensalt()));
        userDAO.update(user);

        AuditLogService.log("Password Reset Completed", user.getFullName(), user.getFullName(), "M", "SUCCESSFUL");
        msg(FacesMessage.SEVERITY_INFO, "Password changed successfully! You can now log in.");

        // Reset state
        generatedToken = null;
        targetUserId = null;
        tokenSent = false;
        token = null;
        newPassword = null;
        confirmPassword = null;
        identifier = null;
        return null;
    }

    // --- helpers ---
    private User resolveUser(String id) {
        User u = userDAO.findByEmail(id);
        if (u == null) u = userDAO.findByNationalId(id);
        if (u == null) u = userDAO.findByMembershipNumber(id);
        return u;
    }

    private void msg(FacesMessage.Severity sev, String text) {
        FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(sev, text, null));
    }

    private String esc(String s) { return s == null ? "" : s.replace("<","&lt;").replace(">","&gt;"); }

    // Getters & Setters
    public String getIdentifier() { return identifier; }
    public void setIdentifier(String identifier) { this.identifier = identifier; }

    public boolean isTokenSent() { return tokenSent; }

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }

    public String getNewPassword() { return newPassword; }
    public void setNewPassword(String newPassword) { this.newPassword = newPassword; }

    public String getConfirmPassword() { return confirmPassword; }
    public void setConfirmPassword(String confirmPassword) { this.confirmPassword = confirmPassword; }
}
