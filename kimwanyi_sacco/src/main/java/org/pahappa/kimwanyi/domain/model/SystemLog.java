package org.pahappa.kimwanyi.domain.model;

import javax.persistence.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** An audit entry: who did what, when, and whether it worked. */
@Entity
@Table(name = "system_logs")
public class SystemLog {

    public static final String SUCCESSFUL = "SUCCESSFUL";
    public static final String FAILED = "FAILED";
    public static final String INFO = "INFO";

    /** Badges shown in the logs page. */
    public static final String ADMIN = "A";
    public static final String MEMBER = "M";
    public static final String UNKNOWN = "U";

    private static final DateTimeFormatter DISPLAY = DateTimeFormatter.ofPattern("yyyy-MM-dd (HH:mm:ss)");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    @Column(name = "action", nullable = false, columnDefinition = "text")
    private String action;

    @Column(name = "actor_name", length = 120)
    private String actorName;

    @Column(name = "status", nullable = false, length = 20)
    private String status;

    @Column(name = "actor_type", length = 1)
    private String actorType;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected SystemLog() {
        // required by Hibernate
    }

    public SystemLog(String action, String actorName, String actorType, String status, String ipAddress) {
        this.action = action;
        this.actorName = shorten(actorName, 120);
        this.actorType = actorType;
        this.status = status;
        this.ipAddress = shorten(ipAddress, 45);
    }

    public static SystemLog by(User user, String action, String status) {
        return new SystemLog(action, user.getFullName(), user.isAdministrator() ? ADMIN : MEMBER, status, null);
    }

    private static String shorten(String value, int length) {
        return value == null || value.length() <= length ? value : value.substring(0, length);
    }

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public String getIpAddress() { return ipAddress; }
    public String getAction() { return action; }
    public String getActorName() { return actorName; }
    public String getStatus() { return status; }
    public String getActorType() { return actorType; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    public String getCreatedAtDisplay() {
        return createdAt != null ? createdAt.format(DISPLAY) : "";
    }
}
