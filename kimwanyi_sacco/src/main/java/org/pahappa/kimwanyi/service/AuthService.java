package org.pahappa.kimwanyi.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.mindrot.jbcrypt.BCrypt;
import org.pahappa.kimwanyi.dao.UserDAO;
import org.pahappa.kimwanyi.dao.SystemLogDAO;
import org.pahappa.kimwanyi.dto.AuthResult;
import org.pahappa.kimwanyi.model.User;
import org.pahappa.kimwanyi.model.SystemLog;

public class AuthService {

    private static final Logger logger = LoggerFactory.getLogger(AuthService.class);

    private final UserDAO userDAO = new UserDAO();
    private final SystemLogDAO systemLogDAO = new SystemLogDAO();

    public AuthResult login(String identifier, String plainPassword) {
        return login(identifier, plainPassword, null);
    }

    public AuthResult login(String identifier, String plainPassword, String ipAddress) {
        if (identifier == null || identifier.isBlank() || plainPassword == null || plainPassword.isBlank()) {
            throw new IllegalArgumentException("Identifier and password are required");
        }

        // 1. Try admin by username
        User user = userDAO.findByUsername(identifier);
        
        // 2. Try member by National ID
        if (user == null) {
            user = userDAO.findByNationalId(identifier);
        }
        
        // 3. Try member by membership number (if provided)
        if (user == null) {
            user = userDAO.findByMembershipNumber(identifier);
        }

        // 4. Try member by email
        if (user == null) {
            user = userDAO.findByEmail(identifier);
        }

        if (user != null && BCrypt.checkpw(plainPassword, user.getPasswordHash())) {
            if (!"ACTIVE".equals(user.getStatus())) {
                logger.warn("Login failed: Deactivated account. Identifier: {}, IP: {}", identifier, ipAddress);
                writeLog("Logged In", user.getFullName(), "ROLE_ADMIN".equals(user.getRole()) ? "A" : "M", "FAILED", ipAddress);
                throw new IllegalArgumentException("This account has been deactivated");
            }
            logger.info("Login successful. Identifier: {}, IP: {}", identifier, ipAddress);
            writeLog("Logged In", user.getFullName(), "ROLE_ADMIN".equals(user.getRole()) ? "A" : "M", "SUCCESSFUL", ipAddress);
            
            AuthResult.Role roleEnum = "ROLE_ADMIN".equals(user.getRole()) ? AuthResult.Role.ADMIN : AuthResult.Role.MEMBER;
            return new AuthResult(roleEnum, user.getId(), user.getFullName());
        }

        logger.warn("Login failed: Invalid credentials. Identifier: {}, IP: {}", identifier, ipAddress);
        writeLog("Logged In", identifier, "U", "FAILED", ipAddress);
        throw new IllegalArgumentException("Invalid credentials.");
    }

    public void recordLogout(String displayName, String actorType, String ipAddress) {
        writeLog("Logged Out", displayName, actorType, "SUCCESSFUL", ipAddress);
    }

    private void writeLog(String action, String actorName, String actorType,
                          String status, String ipAddress) {
        try {
            SystemLog log = new SystemLog();
            log.setAction(action);
            log.setActorName(actorName);
            log.setActorType(actorType);
            log.setStatus(status);
            log.setIpAddress(ipAddress);
            systemLogDAO.save(log);
        } catch (Exception e) {
            logger.error("Failed to write system log to database.", e);
        }
    }
}