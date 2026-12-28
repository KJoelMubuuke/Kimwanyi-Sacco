package org.pahappa.kimwanyi.domain.port;

import org.pahappa.kimwanyi.domain.model.User;

import java.util.List;
import java.util.Optional;

public interface UserRepository {

    void add(User user);

    Optional<User> findById(Long id);

    Optional<User> findAdministrator(String username);

    /** Finds a member by national ID, membership number or email. */
    Optional<User> findMember(String identifier);

    boolean memberExists(String nationalId, String email);

    boolean membershipNumberExists(String membershipNumber);

    List<User> findAllMembers();
}
