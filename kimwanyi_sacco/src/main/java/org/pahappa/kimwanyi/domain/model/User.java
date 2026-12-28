package org.pahappa.kimwanyi.domain.model;

import javax.persistence.*;
import java.time.LocalDateTime;

/**
 * Anyone who can sign in. Members have a national ID and membership number,
 * administrators have a username. Accounts are deactivated, never deleted.
 */
@Entity
@Table(name = "users")
public class User {

    public enum Role { ROLE_ADMIN, ROLE_MEMBER }

    public enum Status { ACTIVE, DEACTIVATED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "username", unique = true, length = 60)
    private String username;

    @Column(name = "national_id", unique = true, length = 30)
    private String nationalId;

    @Column(name = "membership_number", unique = true, length = 20)
    private String membershipNumber;

    @Column(name = "full_name", nullable = false, length = 120)
    private String fullName;

    @Column(name = "gender", length = 10)
    private String gender;

    @Column(name = "phone_number", length = 20)
    private String phoneNumber;

    @Column(name = "email", length = 120)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private Status status = Status.ACTIVE;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 20)
    private Role role;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @OneToOne(mappedBy = "user", fetch = FetchType.LAZY)
    private SavingsAccount savingsAccount;

    protected User() {
        // required by Hibernate
    }

    public static User member(String nationalId, String membershipNumber, String fullName, String gender,
                              String phoneNumber, String email, String passwordHash) {
        if (nationalId == null || !nationalId.matches("[A-Za-z0-9]{14}")) {
            throw new DomainException("National ID must be exactly 14 letters and digits.");
        }
        if (email == null || email.isBlank()) {
            throw new DomainException("Email address is required.");
        }
        User user = new User();
        user.role = Role.ROLE_MEMBER;
        user.nationalId = nationalId;
        user.membershipNumber = membershipNumber;
        user.passwordHash = passwordHash;
        user.updateDetails(fullName, gender, phoneNumber, email);
        return user;
    }

    public static User administrator(String username, String fullName, String passwordHash) {
        if (username == null || username.isBlank()) {
            throw new DomainException("Username is required.");
        }
        User user = new User();
        user.role = Role.ROLE_ADMIN;
        user.username = username.trim();
        user.fullName = fullName;
        user.passwordHash = passwordHash;
        return user;
    }

    public final void updateDetails(String fullName, String gender, String phoneNumber, String email) {
        String name = fullName == null ? "" : fullName.trim();
        if (!name.matches("\\p{L}[\\p{L} .'-]{1,119}")) {
            throw new DomainException("Full name must be 2 to 120 characters, using letters only.");
        }
        if (gender == null || gender.isBlank()) {
            throw new DomainException("Gender is required.");
        }
        if (phoneNumber != null && !phoneNumber.isBlank() && !phoneNumber.matches("(\\+256|0)[0-9]{9}")) {
            throw new DomainException("Phone number must be a valid Uganda number.");
        }
        if (email != null && !email.isBlank()
                && !email.matches("[a-zA-Z0-9._%+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,}")) {
            throw new DomainException("Email address is not valid.");
        }
        this.fullName = name;
        this.gender = gender;
        this.phoneNumber = phoneNumber;
        this.email = email;
    }

    public void changePasswordHash(String newHash) {
        this.passwordHash = newHash;
    }

    public void activate() {
        status = Status.ACTIVE;
    }

    public void deactivate() {
        status = Status.DEACTIVATED;
    }

    public boolean isAdministrator() { return role == Role.ROLE_ADMIN; }
    public boolean isMember() { return role == Role.ROLE_MEMBER; }
    public boolean isActive() { return status == Status.ACTIVE; }

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public String getUsername() { return username; }
    public String getNationalId() { return nationalId; }
    public String getMembershipNumber() { return membershipNumber; }
    public String getFullName() { return fullName; }
    public String getGender() { return gender; }
    public String getPhoneNumber() { return phoneNumber; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public Status getStatus() { return status; }
    public Role getRole() { return role; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
