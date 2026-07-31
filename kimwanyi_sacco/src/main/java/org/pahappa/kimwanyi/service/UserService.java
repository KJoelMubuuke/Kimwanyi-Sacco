package org.pahappa.kimwanyi.service;

import org.hibernate.Session;
import org.mindrot.jbcrypt.BCrypt;
import org.pahappa.kimwanyi.dao.UserDAO;
import org.pahappa.kimwanyi.model.SavingsAccount;
import org.pahappa.kimwanyi.model.User;
import org.pahappa.kimwanyi.util.HibernateUtil;

import java.math.BigDecimal;

public class UserService {

    private final UserDAO userDAO = new UserDAO();

    public User registerMember(String nationalId, String fullName, String gender,
                               String phoneNumber, String email, String plainPassword) {

        if (gender == null || gender.isBlank())
            throw new IllegalArgumentException("Gender must not be null.");
        if (nationalId == null || !nationalId.matches("[A-Za-z0-9]{14}"))
            throw new IllegalArgumentException("National ID must be exactly 14 alphanumeric characters.");

        if (fullName == null || !fullName.matches("[A-Za-z ]{2,120}"))
            throw new IllegalArgumentException("Full name must be 2–120 characters, letters and spaces only.");

        if (phoneNumber != null && !phoneNumber.isBlank()
                && !phoneNumber.matches("(\\+256|0)[0-9]{9}"))
            throw new IllegalArgumentException("Phone number must be a valid Uganda number.");

        if (email == null || !email.matches("[a-zA-Z0-9._%+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,}"))
            throw new IllegalArgumentException("Email address is not valid.");

        if (plainPassword == null || !plainPassword.matches("(?=.*[A-Za-z])(?=.*[0-9]).{8,}"))
            throw new IllegalArgumentException("Password must be at least 8 characters and contain both letters and numbers.");

        if (userDAO.findByNationalId(nationalId) != null) {
            throw new IllegalArgumentException("A member with this national ID already exists");
        }

        String year = String.valueOf(java.time.Year.now().getValue());
        String generatedMembershipNumber;
        while (true) {
            String randomPart = java.util.UUID.randomUUID().toString().substring(0, 5).toUpperCase();
            generatedMembershipNumber = "KS-" + year + "-" + randomPart;
            if (userDAO.findByMembershipNumber(generatedMembershipNumber) == null) {
                break;
            }
        }

        org.hibernate.Transaction tx = null;
        Session session = HibernateUtil.getSessionFactory().openSession();
        try {
            tx = session.beginTransaction();

            User user = new User();
            user.setNationalId(nationalId);
            user.setMembershipNumber(generatedMembershipNumber);
            user.setFullName(fullName);
            user.setGender(gender);
            user.setPhoneNumber(phoneNumber);
            user.setEmail(email);
            user.setPasswordHash(BCrypt.hashpw(plainPassword, BCrypt.gensalt()));
            user.setStatus("ACTIVE");
            user.setRole("ROLE_MEMBER");
            session.persist(user);

            SavingsAccount account = new SavingsAccount();
            account.setUser(user);
            // Changed from 20000.00 to 0.00 as requested by the user
            account.setBalance(new BigDecimal("0.00"));
            session.persist(account);

            tx.commit();
            AuditLogService.log("Member Registration", "Registered " + fullName, fullName, "M", "SUCCESSFUL");
            return user;

        } catch (Exception e) {
            if (tx != null) tx.rollback();
            AuditLogService.log("Member Registration", "Failed for " + fullName, fullName + " (FAILED)", "M", "FAILED");
            throw e;
        } finally {
            session.close();
        }
    }

    public void updatePassword(Long userId, String newPlainPassword) {
        if (newPlainPassword == null || !newPlainPassword.matches("(?=.*[A-Za-z])(?=.*[0-9]).{8,}")) {
            throw new IllegalArgumentException("Password must be at least 8 characters and contain both letters and numbers.");
        }
        
        User user = userDAO.findById(userId);
        if (user == null) {
            throw new IllegalStateException("User not found: " + userId);
        }
        
        user.setPasswordHash(BCrypt.hashpw(newPlainPassword, BCrypt.gensalt()));
        userDAO.update(user);
    }

    public void deactivate(Long userId) {
        User user = userDAO.findById(userId);
        if (user == null) {
            throw new IllegalStateException("User not found: " + userId);
        }
        user.setStatus("DEACTIVATED");
        userDAO.update(user);
    }

    public void activate(Long userId) {
        User user = userDAO.findById(userId);
        if (user == null) {
            throw new IllegalStateException("User not found: " + userId);
        }
        user.setStatus("ACTIVE");
        userDAO.update(user);
    }

    public void updateMemberDetails(Long userId, String fullName, String gender,
                                     String phoneNumber, String email) {
        if (fullName == null || !fullName.matches("[A-Za-z ]{2,120}"))
            throw new IllegalArgumentException("Full name must be 2–120 characters, letters and spaces only.");
        if (phoneNumber != null && !phoneNumber.isBlank()
                && !phoneNumber.matches("(\\+256|0)[0-9]{9}"))
            throw new IllegalArgumentException("Phone number must be a valid Uganda number.");
        if (email != null && !email.isBlank()
                && !email.matches("[a-zA-Z0-9._%+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,}"))
            throw new IllegalArgumentException("Email address is not valid.");

        User user = userDAO.findById(userId);
        if (user == null) throw new IllegalStateException("User not found: " + userId);
        if (!"ROLE_MEMBER".equals(user.getRole()))
            throw new IllegalArgumentException("Only member details can be edited here.");

        user.setFullName(fullName);
        user.setGender(gender);
        user.setPhoneNumber(phoneNumber);
        user.setEmail(email);
        userDAO.update(user);
        AuditLogService.log("Member Details Updated", "Updated " + fullName, fullName, "A", "SUCCESSFUL");
    }

    public User findById(Long userId) {
        return userDAO.findById(userId);
    }
}
