package org.pahappa.kimwanyi.domain.port;

import org.pahappa.kimwanyi.domain.model.SystemLog;

import java.util.List;

public interface AuditTrail {

    void record(SystemLog entry);

    /** Newest first. "ALL" or blank means no filter. */
    List<SystemLog> find(String status, String actorType, String search, int first, int limit);

    long count(String status, String actorType, String search);
}
