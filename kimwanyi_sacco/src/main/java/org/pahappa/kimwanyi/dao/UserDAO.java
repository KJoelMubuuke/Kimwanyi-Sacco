package org.pahappa.kimwanyi.dao;

import org.hibernate.Session;
import org.pahappa.kimwanyi.model.User;
import org.pahappa.kimwanyi.util.HibernateUtil;

import java.util.List;

public class UserDAO {

    public void save(User user) {
        HibernateUtil.executeInTransaction(session -> session.persist(user));
    }

    public void update(User user) {
        HibernateUtil.executeInTransaction(session -> session.merge(user));
    }

    public User findById(Long id) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.get(User.class, id);
        }
    }

    public User findByUsername(String username) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("FROM User WHERE username = :username AND role = 'ROLE_ADMIN'", User.class)
                    .setParameter("username", username)
                    .setMaxResults(1)
                    .uniqueResult();
        }
    }

    public User findByNationalId(String nationalId) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("FROM User WHERE nationalId = :nationalId AND role = 'ROLE_MEMBER'", User.class)
                    .setParameter("nationalId", nationalId)
                    .setMaxResults(1)
                    .uniqueResult();
        }
    }

    public User findByMembershipNumber(String membershipNumber) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("FROM User WHERE membershipNumber = :membershipNumber AND role = 'ROLE_MEMBER'", User.class)
                    .setParameter("membershipNumber", membershipNumber)
                    .setMaxResults(1)
                    .uniqueResult();
        }
    }

    public User findByEmail(String email) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("FROM User WHERE email = :email", User.class)
                    .setParameter("email", email)
                    .setMaxResults(1)
                    .uniqueResult();
        }
    }

    public List<User> searchMembersByName(String nameQuery) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("FROM User WHERE role = 'ROLE_MEMBER' AND lower(fullName) LIKE :query ORDER BY fullName", User.class)
                    .setParameter("query", "%" + nameQuery.toLowerCase() + "%")
                    .list();
        }
    }

    public List<User> findAllMembers() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("FROM User WHERE role = 'ROLE_MEMBER' ORDER BY createdAt DESC", User.class).list();
        }
    }
}
