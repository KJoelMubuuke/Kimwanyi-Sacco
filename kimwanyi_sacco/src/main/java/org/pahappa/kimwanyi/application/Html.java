package org.pahappa.kimwanyi.application;

/** Makes user-supplied text safe to put in an HTML email. */
final class Html {

    private Html() {
    }

    static String escape(String text) {
        return text == null ? "" : text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
