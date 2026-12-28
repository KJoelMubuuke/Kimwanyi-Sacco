package org.pahappa.kimwanyi.web.bean;

import org.pahappa.kimwanyi.domain.model.PasswordResetCode;
import org.pahappa.kimwanyi.infrastructure.Application;

import javax.faces.bean.ManagedBean;
import javax.faces.bean.ViewScoped;
import javax.faces.context.FacesContext;
import java.io.Serializable;
import java.util.Map;

@ManagedBean(name = "forgotPasswordBean")
@ViewScoped
public class ForgotPasswordBean implements Serializable {

    // The code lives in the HTTP session, not in this bean: the app uses client-side
    // view state, and the code and its attempt counter must stay on the server.
    private static final String CODE_KEY = ForgotPasswordBean.class.getName() + ".code";

    private String identifier;
    private boolean tokenSent = false;
    private String token;
    private String newPassword;
    private String confirmPassword;

    public String requestReset() {
        session().remove(CODE_KEY);
        // The same message in every case, so this page does not reveal who has an account.
        tokenSent = Messages.attempt(
                () -> Application.get().passwordResets().request(identifier)
                        .ifPresent(code -> session().put(CODE_KEY, code)),
                "If that account exists, a reset code has been sent to the registered email.");
        return null;
    }

    public String confirmReset() {
        if (newPassword == null || !newPassword.equals(confirmPassword)) {
            Messages.error("Passwords do not match.");
            return null;
        }
        PasswordResetCode code = (PasswordResetCode) session().get(CODE_KEY);
        if (Messages.attempt(() -> Application.get().passwordResets().confirm(code, token, newPassword),
                "Password changed successfully! You can now log in.")) {
            session().remove(CODE_KEY);
            tokenSent = false;
            token = null;
            newPassword = null;
            confirmPassword = null;
            identifier = null;
        }
        return null;
    }

    private static Map<String, Object> session() {
        return FacesContext.getCurrentInstance().getExternalContext().getSessionMap();
    }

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
