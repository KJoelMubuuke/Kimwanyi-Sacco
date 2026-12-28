package org.pahappa.kimwanyi.infrastructure.persistence;

import org.pahappa.kimwanyi.domain.model.User;
import org.pahappa.kimwanyi.domain.port.UserRepository;

import java.util.List;
import java.util.Optional;

public class HibernateUserRepository implements UserRepository {

    private final HibernateUnitOfWork unitOfWork;

    public HibernateUserRepository(HibernateUnitOfWork unitOfWork) {
        this.unitOfWork = unitOfWork;
    }

    @Override
    public void add(User user) {
        unitOfWork.session().persist(user);
    }

    @Override
    public Optional<User> findById(Long id) {
        return id == null ? Optional.empty() : Optional.ofNullable(unitOfWork.session().get(User.class, id));
    }

    @Override
    public Optional<User> findAdministrator(String username) {
        return unitOfWork.session()
                .createQuery("FROM User WHERE username = :username AND role = :role", User.class)
                .setParameter("username", username)
                .setParameter("role", User.Role.ROLE_ADMIN)
                .uniqueResultOptional();
    }

    @Override
    public Optional<User> findMember(String identifier) {
        return unitOfWork.session()
                .createQuery("FROM User WHERE role = :role AND (nationalId = :id OR membershipNumber = :id "
                        + "OR lower(email) = lower(:id)) ORDER BY id", User.class)
                .setParameter("role", User.Role.ROLE_MEMBER)
                .setParameter("id", identifier)
                .setMaxResults(1)
                .uniqueResultOptional();
    }

    @Override
    public boolean memberExists(String nationalId, String email) {
        return unitOfWork.session()
                .createQuery("SELECT count(u) FROM User u WHERE u.nationalId = :nationalId "
                        + "OR lower(u.email) = lower(:email)", Long.class)
                .setParameter("nationalId", nationalId)
                .setParameter("email", email)
                .uniqueResult() > 0;
    }

    @Override
    public boolean membershipNumberExists(String membershipNumber) {
        return unitOfWork.session()
                .createQuery("SELECT count(u) FROM User u WHERE u.membershipNumber = :number", Long.class)
                .setParameter("number", membershipNumber)
                .uniqueResult() > 0;
    }

    @Override
    public List<User> findAllMembers() {
        return unitOfWork.session()
                .createQuery("FROM User WHERE role = :role ORDER BY createdAt DESC", User.class)
                .setParameter("role", User.Role.ROLE_MEMBER)
                .list();
    }
}
