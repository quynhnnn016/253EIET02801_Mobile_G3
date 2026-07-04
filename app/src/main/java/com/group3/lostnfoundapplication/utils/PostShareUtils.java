package com.group3.lostnfoundapplication.utils;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Detects and parses the "shared post" chat message convention used by the web
 * client (see client-site's {@code chat.component.ts#maybeSendPostContextMessage}
 * / {@code extractPostContext}). There is no dedicated message type for this on
 * the backend — it's a plain TEXT message formatted as:
 * {@code "[Bài đang trao đổi] {postTitle}: {origin}/items/{postId}"}.
 * This mirrors that same parsing so the Android chat bubble can render a
 * tappable post card instead of the raw text/link.
 */
public final class PostShareUtils {

    private static final String PREFIX = "[Bài đang trao đổi]";

    private static final Pattern POST_ID_PATTERN =
            Pattern.compile("/items/([a-fA-F\\d]{24})");

    private static final Pattern TITLE_PATTERN =
            Pattern.compile("^\\[Bài đang trao đổi\\]\\s*(.*?):\\s*(?:https?://\\S+|/items/\\w+)");

    private PostShareUtils() { }

    public static boolean isPostShareMessage(String content) {
        return content != null && content.trim().startsWith(PREFIX) && extractPostId(content) != null;
    }

    /** @return the 24-hex Mongo post id embedded in the message, or null if not found. */
    public static String extractPostId(String content) {
        if (content == null) return null;
        Matcher m = POST_ID_PATTERN.matcher(content);
        return m.find() ? m.group(1) : null;
    }

    /** @return the post title parsed from the message text, or a generic fallback. */
    public static String extractTitle(String content, String fallback) {
        if (content != null) {
            Matcher m = TITLE_PATTERN.matcher(content.trim());
            if (m.find()) {
                String title = m.group(1).trim();
                if (!title.isEmpty()) return title;
            }
        }
        return fallback;
    }
}
