package org.pahappa.kimwanyi.web.bean;

import org.pahappa.kimwanyi.application.AuthResult;
import org.pahappa.kimwanyi.infrastructure.Application;
import javax.faces.bean.ManagedBean;
import javax.faces.bean.SessionScoped;
import javax.faces.context.FacesContext;
import javax.servlet.http.HttpServletRequest;
import java.io.Serializable;

@ManagedBean(name = "loginBean")
@SessionScoped
public class LoginBean implements Serializable {

    private String identifier;
    private String password;

    // Set on successful login, read by pages/redirect logic.
    private AuthResult currentUser;

    /**
     * Called by the login form's command button.
     * Returns a JSF navigation outcome (a page name) on success,
     * or null (stay on the same page) on failure, with an error message queued.
     */
    public String login() {
        String submitted = password;
        password = null; // never keep the plain text around
        boolean signedIn = Messages.attempt(() ->
                currentUser = Application.get().accounts().signIn(identifier, submitted, getClientIp()), null);
        if (!signedIn) {
            return null;
        }
        request().changeSessionId(); // prevents session fixation
        return currentUser.getRole() == AuthResult.Role.ADMIN
                ? "/admin/dashboard.xhtml?faces-redirect=true"
                : "/member/dashboard.xhtml?faces-redirect=true";
    }

    public String logout() {
        // Record logout before session is destroyed
        if (currentUser != null) {
            Messages.attempt(() -> Application.get().accounts().recordSignOut(currentUser, getClientIp()), null);
        }
        FacesContext.getCurrentInstance().getExternalContext().invalidateSession();
        return "/login.xhtml?faces-redirect=true";
    }

    public boolean isLoggedIn() {
        return currentUser != null;
    }

    private static HttpServletRequest request() {
        return (HttpServletRequest) FacesContext.getCurrentInstance().getExternalContext().getRequest();
    }

    /**
     * The address of the direct connection. X-Forwarded-For is ignored because
     * anyone can send that header; behind a proxy, use Tomcat's RemoteIpValve.
     */
    private static String getClientIp() {
        return request().getRemoteAddr();
    }

    // --- getters/setters ---
    public String getIdentifier() { return identifier; }
    public void setIdentifier(String identifier) { this.identifier = identifier; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public AuthResult getCurrentUser() { return currentUser; }
}
