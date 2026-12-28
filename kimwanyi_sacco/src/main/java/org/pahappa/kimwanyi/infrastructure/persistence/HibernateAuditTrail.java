package org.pahappa.kimwanyi.infrastructure.persistence;

import org.hibernate.query.Query;
import org.pahappa.kimwanyi.domain.model.SystemLog;
import org.pahappa.kimwanyi.domain.port.AuditTrail;

import java.util.List;

public class HibernateAuditTrail implements AuditTrail {

    private final HibernateUnitOfWork unitOfWork;

    public HibernateAuditTrail(HibernateUnitOfWork unitOfWork) {
        this.unitOfWork = unitOfWork;
    }

    @Override
    public void record(SystemLog entry) {
        unitOfWork.session().persist(entry);
    }

    @Override
    public List<SystemLog> find(String status, String actorType, String search, int first, int limit) {
        String hql = "FROM SystemLog l" + where(status, actorType, search) + " ORDER BY l.createdAt DESC, l.id DESC";
        return bind(unitOfWork.session().createQuery(hql, SystemLog.class), status, actorType, search)
                .setFirstResult(first)
                .setMaxResults(limit)
                .list();
    }

    @Override
    public long count(String status, String actorType, String search) {
        String hql = "SELECT count(l) FROM SystemLog l" + where(status, actorType, search);
        return bind(unitOfWork.session().createQuery(hql, Long.class), status, actorType, search).uniqueResult();
    }

    private static String where(String status, String actorType, String search) {
        return " WHERE 1 = 1"
                + (isSet(status) ? " AND l.status = :status" : "")
                + (isSet(actorType) ? " AND l.actorType = :actorType" : "")
                + (isSet(search) ? " AND (lower(l.action) LIKE :search OR lower(l.actorName) LIKE :search"
                        + " OR l.ipAddress LIKE :search)" : "");
    }

    private static <T> Query<T> bind(Query<T> query, String status, String actorType, String search) {
        if (isSet(status)) {
            query.setParameter("status", status);
        }
        if (isSet(actorType)) {
            query.setParameter("actorType", actorType);
        }
        if (isSet(search)) {
            query.setParameter("search", "%" + search.trim().toLowerCase() + "%");
        }
        return query;
    }

    private static boolean isSet(String filter) {
        return filter != null && !filter.isBlank() && !"ALL".equalsIgnoreCase(filter);
    }
}
