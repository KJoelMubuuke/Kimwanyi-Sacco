package org.pahappa.kimwanyi.application;

import org.pahappa.kimwanyi.domain.model.DomainException;
import org.pahappa.kimwanyi.domain.model.PasswordResetCode;
import org.pahappa.kimwanyi.domain.model.SystemLog;
import org.pahappa.kimwanyi.domain.model.User;
import org.pahappa.kimwanyi.domain.port.AuditTrail;
import org.pahappa.kimwanyi.domain.port.UserRepository;

import java.time.Clock;
import java.util.Optional;

/** Lets a member choose a new password after proving they own the email address. */
public class PasswordResetService {

    private final UnitOfWork unitOfWork;
    private final UserRepository users;
    private final AuditTrail audit;
    private final PasswordHasher hasher;
    private final Mailer mailer;
    private final Clock clock;

    public PasswordResetService(UnitOfWork unitOfWork, UserRepository users, AuditTrail audit,
                                PasswordHasher hasher, Mailer mailer, Clock clock) {
        this.unitOfWork = unitOfWork;
        this.users = users;
        this.audit = audit;
        this.hasher = hasher;
        this.mailer = mailer;
        this.clock = clock;
    }

    /**
     * Emails a code if the member can reset their password. Callers must show the
     * same message either way, so the page does not reveal which accounts exist.
     */
    public Optional<PasswordResetCode> request(String identifier) {
        if (identifier == null || identifier.isBlank()) {
            throw new DomainException("Please enter your email, national ID or membership number.");
        }
        Optional<User> member = unitOfWork.run(() -> {
            Optional<User> found = users.findMember(identifier.trim())
                    .filter(User::isActive)
                    .filter(user -> user.getEmail() != null && !user.getEmail().isBlank());
            found.ifPresent(user -> audit.record(SystemLog.by(user, "Password Reset Requested", SystemLog.INFO)));
            return found;
        });
        return member.map(user -> {
            PasswordResetCode code = PasswordResetCode.issue(user.getId(), clock.instant());
            mailer.send(user.getEmail(), "Password Reset Code - Kimwanyi SACCO",
                    "<p>Hello <strong>" + Html.escape(user.getFullName()) + "</strong>,</p>"
                            + "<p>Your password reset code is:</p><h2>" + code.value() + "</h2>"
                            + "<p>Enter it within " + PasswordResetCode.LIFETIME.toMinutes() + " minutes.</p>"
                            + "<p>If you did not ask for this, ignore this email.</p>");
            return code;
        });
    }

    public void confirm(PasswordResetCode code, String answer, String newPassword) {
        // Checked first, so a weak password does not use up an attempt.
        PasswordPolicy.check(newPassword);
        if (code == null || !code.redeem(answer, clock.instant())) {
            throw new DomainException("Invalid or expired code. Check it, or request a new one.");
        }
        unitOfWork.execute(() -> {
            User user = users.findById(code.userId())
                    .orElseThrow(() -> new DomainException("Account not found"));
            user.changePasswordHash(hasher.hash(newPassword));
            audit.record(SystemLog.by(user, "Password Reset Completed", SystemLog.SUCCESSFUL));
        });
    }
}
