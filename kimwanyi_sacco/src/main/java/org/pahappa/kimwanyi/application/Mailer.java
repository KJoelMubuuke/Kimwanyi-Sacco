package org.pahappa.kimwanyi.application;

public interface Mailer {

    /** Sends in the background. A failure is logged and never breaks the use case. */
    void send(String to, String subject, String html);
}
