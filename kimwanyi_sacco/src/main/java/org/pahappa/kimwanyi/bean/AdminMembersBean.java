package org.pahappa.kimwanyi.bean;

import org.pahappa.kimwanyi.dao.UserDAO;
import org.pahappa.kimwanyi.model.User;
import org.pahappa.kimwanyi.service.AuditLogService;
import org.pahappa.kimwanyi.service.UserService;

import javax.faces.application.FacesMessage;
import javax.faces.bean.ManagedBean;
import javax.faces.bean.ViewScoped;
import javax.faces.context.FacesContext;
import java.io.Serializable;
import java.util.List;

@ManagedBean(name = "adminMembersBean")
@ViewScoped
public class AdminMembersBean implements Serializable {

    private final UserService userService = new UserService();
    private final UserDAO userDAO = new UserDAO();

    // --- Registration form fields ---
    private String nationalId;
    private String fullName;
    private String gender;
    private String phoneNumber;
    private String email;
    private String password;

    // --- Password change fields ---
    private Long selectedUserId;
    private String newPassword;

    // --- Edit member fields ---
    private Long editUserId;
    private String editFullName;
    private String editGender;
    private String editPhoneNumber;
    private String editEmail;

    public List<User> getAllMembers() {
        return userDAO.findAllMembers();
    }

    public String registerMember() {
        try {
            userService.registerMember(nationalId, fullName, gender, phoneNumber, email, password);
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_INFO,
                            "Member '" + fullName + "' registered successfully.", null));
            nationalId = null; fullName = null; gender = null;
            phoneNumber = null; email = null; password = null;
        } catch (Exception e) {
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, e.getMessage(), null));
        }
        return null;
    }

    public String deactivate(Long userId) {
        try {
            userService.deactivate(userId);
            AuditLogService.log("User Deactivated", "User ID: " + userId, "Admin", "A", "INFO");
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_INFO, "Member account deactivated.", null));
        } catch (Exception e) {
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, e.getMessage(), null));
        }
        return null;
    }

    public String activate(Long userId) {
        try {
            userService.activate(userId);
            AuditLogService.log("User Activated", "User ID: " + userId, "Admin", "A", "SUCCESSFUL");
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_INFO, "Member account activated.", null));
        } catch (Exception e) {
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, e.getMessage(), null));
        }
        return null;
    }

    // --- Prepare edit panel ---
    public void prepareEdit(Long userId) {
        User u = userDAO.findById(userId);
        if (u != null) {
            this.editUserId    = u.getId();
            this.editFullName  = u.getFullName();
            this.editGender    = u.getGender();
            this.editPhoneNumber = u.getPhoneNumber();
            this.editEmail     = u.getEmail();
        }
    }

    public String updateMember() {
        if (editUserId == null) {
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "No member selected.", null));
            return null;
        }
        try {
            userService.updateMemberDetails(editUserId, editFullName, editGender, editPhoneNumber, editEmail);
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_INFO, "Member details updated successfully.", null));
            editUserId = null; editFullName = null; editGender = null;
            editPhoneNumber = null; editEmail = null;
        } catch (Exception e) {
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, e.getMessage(), null));
        }
        return null;
    }

    public void cancelEdit() {
        editUserId = null; editFullName = null; editGender = null;
        editPhoneNumber = null; editEmail = null;
    }

    // --- Password change ---
    public void preparePasswordChange(Long userId) {
        this.selectedUserId = userId;
        this.newPassword = null;
    }

    public String changeUserPassword() {
        if (selectedUserId == null || newPassword == null || newPassword.isBlank()) {
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "Please provide a new password.", null));
            return null;
        }
        try {
            userService.updatePassword(selectedUserId, newPassword);
            AuditLogService.log("Password Changed (Admin)", "User ID: " + selectedUserId, "Admin", "A", "SUCCESSFUL");
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_INFO, "Password updated successfully.", null));
            this.selectedUserId = null;
            this.newPassword = null;
        } catch (Exception e) {
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, e.getMessage(), null));
        }
        return null;
    }

    // --- Getters & Setters ---
    public String getNationalId() { return nationalId; }
    public void setNationalId(String v) { this.nationalId = v; }

    public String getFullName() { return fullName; }
    public void setFullName(String v) { this.fullName = v; }

    public String getGender() { return gender; }
    public void setGender(String v) { this.gender = v; }

    public String getPhoneNumber() { return phoneNumber; }
    public void setPhoneNumber(String v) { this.phoneNumber = v; }

    public String getEmail() { return email; }
    public void setEmail(String v) { this.email = v; }

    public String getPassword() { return password; }
    public void setPassword(String v) { this.password = v; }

    public Long getSelectedUserId() { return selectedUserId; }
    public void setSelectedUserId(Long v) { this.selectedUserId = v; }

    public String getNewPassword() { return newPassword; }
    public void setNewPassword(String v) { this.newPassword = v; }

    public Long getEditUserId() { return editUserId; }
    public void setEditUserId(Long v) { this.editUserId = v; }

    public String getEditFullName() { return editFullName; }
    public void setEditFullName(String v) { this.editFullName = v; }

    public String getEditGender() { return editGender; }
    public void setEditGender(String v) { this.editGender = v; }

    public String getEditPhoneNumber() { return editPhoneNumber; }
    public void setEditPhoneNumber(String v) { this.editPhoneNumber = v; }

    public String getEditEmail() { return editEmail; }
    public void setEditEmail(String v) { this.editEmail = v; }
}
