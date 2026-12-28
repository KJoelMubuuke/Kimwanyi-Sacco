package org.pahappa.kimwanyi.domain.port;

import org.pahappa.kimwanyi.domain.model.SavingsAccount;
import org.pahappa.kimwanyi.domain.model.Transaction;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface SavingsRepository {

    void add(SavingsAccount account);

    void add(Transaction transaction);

    Optional<SavingsAccount> findByMember(Long userId);

    boolean hasEntry(Long accountId, String description, LocalDateTime from, LocalDateTime until);

    /** Newest first. A null member means every member; a blank type means every type. */
    List<Transaction> findTransactions(Long userId, String type, int first, int limit);

    long countTransactions(Long userId, String type);
}
