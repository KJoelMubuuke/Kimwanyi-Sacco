package org.pahappa.kimwanyi.web.bean;

import org.pahappa.kimwanyi.domain.model.DomainException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.faces.application.FacesMessage;
import javax.faces.context.FacesContext;

/** Runs a page action and shows the result, without leaking technical details. */
final class Messages {

    private static final Logger LOG = LoggerFactory.getLogger(Messages.class);

    private Messages() {
    }

    /** Returns true if the action worked. */
    static boolean attempt(Runnable action, String successMessage) {
        try {
            action.run();
            if (successMessage != null) {
                info(successMessage);
            }
            return true;
        } catch (DomainException e) {
            error(e.getMessage());
        } catch (RuntimeException e) {
            LOG.error("Page action failed", e);
            error("Something went wrong. Please try again later.");
        }
        return false;
    }

    static void info(String message) {
        add(FacesMessage.SEVERITY_INFO, message);
    }

    static void error(String message) {
        add(FacesMessage.SEVERITY_ERROR, message);
    }

    private static void add(FacesMessage.Severity severity, String message) {
        FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(severity, message, null));
    }
}
