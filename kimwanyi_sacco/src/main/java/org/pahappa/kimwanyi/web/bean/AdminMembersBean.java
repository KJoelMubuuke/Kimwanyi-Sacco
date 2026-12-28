package org.pahappa.kimwanyi.web.bean;

import org.pahappa.kimwanyi.domain.model.User;
import org.pahappa.kimwanyi.infrastructure.Application;
import javax.faces.bean.ManagedBean;
import javax.faces.bean.ManagedProperty;
import javax.faces.bean.ViewScoped;
import java.io.Serializable;
import java.util.List;

@ManagedBean(name = "adminMembersBean")
@ViewScoped
public class AdminMembersBean implements Serializable {

    @ManagedProperty(value = "#{loginBean}")
    private LoginBean loginBean;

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
        return Application.get().accounts().allMembers();
    }

    public String registerMember() {
        if (Messages.attempt(() -> Application.get().accounts()
                .registerMember(nationalId, fullName, gender, phoneNumber, email, password),
                "Member '" + fullName + "' registered successfully.")) {
            nationalId = null;
            fullName = null;
            gender = null;
            phoneNumber = null;
            email = null;
            password = null;
        }
        return null;
    }

    public String deactivate(Long userId) {
        Messages.attempt(() -> Application.get().accounts().deactivateMember(adminId(), userId),
                "Member account deactivated.");
        return null;
    }

    public String activate(Long userId) {
        Messages.attempt(() -> Application.get().accounts().activateMember(adminId(), userId),
                "Member account activated.");
        return null;
    }

    public void prepareEdit(Long userId) {
        Messages.attempt(() -> {
            User member = Application.get().accounts().findUser(userId);
            editUserId = member.getId();
            editFullName = member.getFullName();
            editGender = member.getGender();
            editPhoneNumber = member.getPhoneNumber();
            editEmail = member.getEmail();
        }, null);
    }

    public String updateMember() {
        if (Messages.attempt(() -> Application.get().accounts()
                .updateMember(adminId(), editUserId, editFullName, editGender, editPhoneNumber, editEmail),
                "Member details updated successfully.")) {
            cancelEdit();
        }
        return null;
    }

    public void cancelEdit() {
        editUserId = null;
        editFullName = null;
        editGender = null;
        editPhoneNumber = null;
        editEmail = null;
    }

    public void preparePasswordChange(Long userId) {
        selectedUserId = userId;
        newPassword = null;
    }

    public String changeUserPassword() {
        if (Messages.attempt(() -> Application.get().accounts()
                .setMemberPassword(adminId(), selectedUserId, newPassword), "Password updated successfully.")) {
            selectedUserId = null;
            newPassword = null;
        }
        return null;
    }

    private Long adminId() {
        return loginBean.getCurrentUser().getUserId();
    }

    public void setLoginBean(LoginBean loginBean) { this.loginBean = loginBean; }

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
