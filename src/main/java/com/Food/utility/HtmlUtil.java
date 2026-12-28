package com.Food.utility;

/**
 * Small helper for safe HTML output in JSP pages.
 */
public final class HtmlUtil {

    private HtmlUtil() {
        // Utility class
    }

    /**
     * Escapes HTML special characters so user text cannot inject markup
     * or script into a page.
     */
    public static String escape(String value) {

        if (value == null) {
            return "";
        }

        StringBuilder out = new StringBuilder(value.length());

        for (int i = 0; i < value.length(); i++) {

            char c = value.charAt(i);

            switch (c) {
                case '&':
                    out.append("&amp;");
                    break;
                case '<':
                    out.append("&lt;");
                    break;
                case '>':
                    out.append("&gt;");
                    break;
                case '"':
                    out.append("&quot;");
                    break;
                case '\'':
                    out.append("&#39;");
                    break;
                default:
                    out.append(c);
            }
        }

        return out.toString();
    }
}
