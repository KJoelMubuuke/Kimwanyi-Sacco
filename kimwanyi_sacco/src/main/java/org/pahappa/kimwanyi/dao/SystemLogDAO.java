package org.pahappa.kimwanyi.dao;

import org.hibernate.Session;
import org.hibernate.Transaction;
import org.pahappa.kimwanyi.model.SystemLog;
import org.pahappa.kimwanyi.util.HibernateUtil;

import java.util.List;

/**
 * Data access object for system audit logs.
 */
public class SystemLogDAO {

    /** Persist a single log entry. */
    public void save(SystemLog log) {
        HibernateUtil.executeInTransaction(session -> session.persist(log));
    }

    /** Fetch the most recent N log entries, newest first. */
    public List<SystemLog> findRecent(int limit) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery(
                            "FROM SystemLog sl ORDER BY sl.createdAt DESC", SystemLog.class)
                    .setMaxResults(limit)
                    .list();
        }
    }

    /** All logs, newest first. */
    public List<SystemLog> findAll() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery(
                            "FROM SystemLog sl ORDER BY sl.createdAt DESC", SystemLog.class)
                    .list();
        }
    }

    /** Filtered logs for the dashboard. */
    public List<SystemLog> findFilteredLogsPaginated(String severity, String actorType, String searchQuery, int first, int pageSize) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            StringBuilder hql = new StringBuilder("FROM SystemLog sl WHERE 1=1 ");
            
            if (severity != null && !severity.isEmpty() && !"ALL".equalsIgnoreCase(severity)) {
                hql.append("AND sl.status = :severity ");
            }
            if (actorType != null && !actorType.isEmpty() && !"ALL".equalsIgnoreCase(actorType)) {
                hql.append("AND sl.actorType = :actorType ");
            }
            if (searchQuery != null && !searchQuery.trim().isEmpty()) {
                hql.append("AND (lower(sl.action) LIKE :search OR lower(sl.actorName) LIKE :search OR sl.ipAddress LIKE :search) ");
            }
            
            hql.append("ORDER BY sl.createdAt DESC");
            
            var query = session.createQuery(hql.toString(), SystemLog.class);
            
            if (severity != null && !severity.isEmpty() && !"ALL".equalsIgnoreCase(severity)) {
                query.setParameter("severity", severity);
            }
            if (actorType != null && !actorType.isEmpty() && !"ALL".equalsIgnoreCase(actorType)) {
                query.setParameter("actorType", actorType);
            }
            if (searchQuery != null && !searchQuery.trim().isEmpty()) {
                query.setParameter("search", "%" + searchQuery.trim().toLowerCase() + "%");
            }
            
            return query.setFirstResult(first).setMaxResults(pageSize).list();
        }
    }

    public long countFilteredLogs(String severity, String actorType, String searchQuery) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            StringBuilder hql = new StringBuilder("SELECT count(sl) FROM SystemLog sl WHERE 1=1 ");
            
            if (severity != null && !severity.isEmpty() && !"ALL".equalsIgnoreCase(severity)) {
                hql.append("AND sl.status = :severity ");
            }
            if (actorType != null && !actorType.isEmpty() && !"ALL".equalsIgnoreCase(actorType)) {
                hql.append("AND sl.actorType = :actorType ");
            }
            if (searchQuery != null && !searchQuery.trim().isEmpty()) {
                hql.append("AND (lower(sl.action) LIKE :search OR lower(sl.actorName) LIKE :search OR sl.ipAddress LIKE :search) ");
            }
            
            var query = session.createQuery(hql.toString(), Long.class);
            
            if (severity != null && !severity.isEmpty() && !"ALL".equalsIgnoreCase(severity)) {
                query.setParameter("severity", severity);
            }
            if (actorType != null && !actorType.isEmpty() && !"ALL".equalsIgnoreCase(actorType)) {
                query.setParameter("actorType", actorType);
            }
            if (searchQuery != null && !searchQuery.trim().isEmpty()) {
                query.setParameter("search", "%" + searchQuery.trim().toLowerCase() + "%");
            }
            
            return query.uniqueResult();
        }
    }
}
