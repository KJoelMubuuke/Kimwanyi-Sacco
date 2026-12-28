package org.pahappa.kimwanyi.domain.model;

/** A business rule was broken. The message is safe to show to the user. */
public class DomainException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public DomainException(String message) {
        super(message);
    }
}
