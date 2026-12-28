package org.pahappa.kimwanyi.application;

import org.pahappa.kimwanyi.domain.model.DomainException;
import org.pahappa.kimwanyi.domain.model.SavingsAccount;
import org.pahappa.kimwanyi.domain.model.SystemLog;
import org.pahappa.kimwanyi.domain.model.User;
import org.pahappa.kimwanyi.domain.port.AuditTrail;
import org.pahappa.kimwanyi.domain.port.SavingsRepository;
import org.pahappa.kimwanyi.domain.port.UserRepository;

import java.time.Year;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Sign-in, registration and managing user accounts. */
public class AccountService {

    private static final int MIN_ADMIN_PASSWORD = 12;

    private final UnitOfWork unitOfWork;
    private final UserRepository users;
    private final SavingsRepository savings;
    private final AuditTrail audit;
    private final PasswordHasher hasher;

    public AccountService(UnitOfWork unitOfWork, UserRepository users, SavingsRepository savings,
                          AuditTrail audit, PasswordHasher hasher) {
        this.unitOfWork = unitOfWork;
        this.users = users;
        this.savings = savings;
        this.audit = audit;
        this.hasher = hasher;
    }

    /** Administrators use their username. Members use their national ID, membership number or email. */
    public AuthResult signIn(String identifier, String password, String ipAddress) {
        if (identifier == null || identifier.isBlank() || password == null || password.isBlank()) {
            throw new DomainException("Identifier and password are required");
        }
        String id = identifier.trim();
        Optional<User> found = unitOfWork.run(() -> users.findAdministrator(id).or(() -> users.findMember(id)));

        if (found.isEmpty() || !hasher.matches(password, found.get().getPasswordHash())) {
            log("Logged In", id, SystemLog.UNKNOWN, SystemLog.FAILED, ipAddress);
            throw new DomainException("Invalid credentials.");
        }
        User user = found.get();
        String badge = user.isAdministrator() ? SystemLog.ADMIN : SystemLog.MEMBER;
        if (!user.isActive()) {
            log("Logged In", user.getFullName(), badge, SystemLog.FAILED, ipAddress);
            throw new DomainException("This account has been deactivated");
        }
        log("Logged In", user.getFullName(), badge, SystemLog.SUCCESSFUL, ipAddress);
        return new AuthResult(user.isAdministrator() ? AuthResult.Role.ADMIN : AuthResult.Role.MEMBER,
                user.getId(), user.getFullName());
    }

    public void recordSignOut(AuthResult user, String ipAddress) {
        log("Logged Out", user.getDisplayName(),
                user.getRole() == AuthResult.Role.ADMIN ? SystemLog.ADMIN : SystemLog.MEMBER,
                SystemLog.SUCCESSFUL, ipAddress);
    }

    /** Creates the member and their savings account together. */
    public User registerMember(String nationalId, String fullName, String gender,
                               String phoneNumber, String email, String password) {
        PasswordPolicy.check(password);
        return unitOfWork.run(() -> {
            if (users.memberExists(nationalId, email)) {
                throw new DomainException("An account with this national ID or email already exists");
            }
            User member = User.member(nationalId, newMembershipNumber(), fullName, gender,
                    phoneNumber, email, hasher.hash(password));
            users.add(member);
            savings.add(SavingsAccount.openFor(member));
            audit.record(SystemLog.by(member, "Member Registration: " + member.getFullName(), SystemLog.SUCCESSFUL));
            return member;
        });
    }

    public User createAdministrator(String username, String password) {
        if (password == null || password.length() < MIN_ADMIN_PASSWORD) {
            throw new DomainException("Password must be at least " + MIN_ADMIN_PASSWORD + " characters");
        }
        return unitOfWork.run(() -> {
            if (users.findAdministrator(username).isPresent()) {
                throw new DomainException("Administrator '" + username + "' already exists");
            }
            User admin = User.administrator(username, "System Administrator", hasher.hash(password));
            users.add(admin);
            audit.record(SystemLog.by(admin, "Administrator Created: " + username, SystemLog.SUCCESSFUL));
            return admin;
        });
    }

    public User findUser(Long userId) {
        return unitOfWork.run(() -> load(userId));
    }

    public List<User> allMembers() {
        return unitOfWork.run(users::findAllMembers);
    }

    /** A user editing their own profile. */
    public void updateOwnProfile(Long userId, String fullName, String phoneNumber, String email) {
        unitOfWork.execute(() -> {
            User user = load(userId);
            user.updateDetails(fullName, user.getGender(), phoneNumber, email);
            audit.record(SystemLog.by(user, "Profile Updated", SystemLog.SUCCESSFUL));
        });
    }

    public void changeOwnPassword(Long userId, String currentPassword, String newPassword) {
        PasswordPolicy.check(newPassword);
        unitOfWork.execute(() -> {
            User user = load(userId);
            if (currentPassword == null || !hasher.matches(currentPassword, user.getPasswordHash())) {
                throw new DomainException("Current password is incorrect.");
            }
            user.changePasswordHash(hasher.hash(newPassword));
            audit.record(SystemLog.by(user, "Password Changed", SystemLog.SUCCESSFUL));
        });
    }

    public void updateMember(Long adminId, Long memberId, String fullName, String gender,
                             String phoneNumber, String email) {
        manageMember(adminId, memberId, "Member Details Updated",
                member -> member.updateDetails(fullName, gender, phoneNumber, email));
    }

    public void setMemberPassword(Long adminId, Long memberId, String newPassword) {
        PasswordPolicy.check(newPassword);
        manageMember(adminId, memberId, "Password Changed (Admin)",
                member -> member.changePasswordHash(hasher.hash(newPassword)));
    }

    public void activateMember(Long adminId, Long memberId) {
        manageMember(adminId, memberId, "Member Activated", User::activate);
    }

    public void deactivateMember(Long adminId, Long memberId) {
        manageMember(adminId, memberId, "Member Deactivated", User::deactivate);
    }

    private void manageMember(Long adminId, Long memberId, String action, java.util.function.Consumer<User> change) {
        unitOfWork.execute(() -> {
            User admin = load(adminId);
            User member = load(memberId);
            if (!admin.isAdministrator() || !member.isMember()) {
                throw new DomainException("Only administrators can manage member accounts");
            }
            change.accept(member);
            audit.record(SystemLog.by(admin, action + ": " + member.getFullName(), SystemLog.SUCCESSFUL));
        });
    }

    private User load(Long userId) {
        return users.findById(userId).orElseThrow(() -> new DomainException("Account not found"));
    }

    private String newMembershipNumber() {
        String number;
        do {
            number = "KS-" + Year.now().getValue() + "-"
                    + UUID.randomUUID().toString().substring(0, 5).toUpperCase();
        } while (users.membershipNumberExists(number));
        return number;
    }

    private void log(String action, String name, String badge, String status, String ipAddress) {
        unitOfWork.execute(() -> audit.record(new SystemLog(action, name, badge, status, ipAddress)));
    }
}
