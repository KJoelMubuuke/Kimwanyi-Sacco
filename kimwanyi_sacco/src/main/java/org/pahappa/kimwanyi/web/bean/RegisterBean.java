package org.pahappa.kimwanyi.web.bean;

import org.pahappa.kimwanyi.infrastructure.Application;
import javax.faces.bean.ManagedBean;
import javax.faces.bean.RequestScoped;

@ManagedBean(name = "registerBean")
@RequestScoped
public class RegisterBean {

    private String nationalId;
    private String fullName;
    private String gender;
    private String phoneNumber;
    private String email;
    private String password;
    private String confirmPassword;

    public String register() {
        if (password == null || !password.equals(confirmPassword)) {
            Messages.error("Passwords do not match");
            return null;
        }
        boolean registered = Messages.attempt(() -> Application.get().accounts()
                .registerMember(nationalId, fullName, gender, phoneNumber, email, password), null);
        return registered ? "/login.xhtml?faces-redirect=true" : null;
    }

    // Getters & Setters
    public String getNationalId() { return nationalId; }
    public void setNationalId(String nationalId) { this.nationalId = nationalId; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }

    public String getPhoneNumber() { return phoneNumber; }
    public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getConfirmPassword() { return confirmPassword; }
    public void setConfirmPassword(String confirmPassword) { this.confirmPassword = confirmPassword; }
}
