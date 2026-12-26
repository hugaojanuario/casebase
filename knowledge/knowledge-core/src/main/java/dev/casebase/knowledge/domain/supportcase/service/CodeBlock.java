package dev.casebase.knowledge.domain.supportcase.service;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A block between lines of three backticks. Read line by line because a regular expression would look for the end of the
 * text again from each block left open.
 */
record CodeBlock(String language, String content, int start, int end) {

    private static final String FENCE = "```";

    /**
     * The next block that starts at a line after {@code from}, or null.
     *
     * @param opening the whole first line, with the language in the first group
     */
    static CodeBlock next(String text, int from, Pattern opening) {
        int line = from == 0 || text.charAt(from - 1) == '\n' ? from : after(text, from);
        while (line < text.length()) {
            int content = after(text, line);
            if (text.startsWith(FENCE, line) && content <= text.length()) {
                Matcher first = opening.matcher(text).region(line, content - 1);
                if (first.matches()) {
                    return closed(text, line, content, first.group(1));
                }
            }
            line = content;
        }
        return null;
    }

    private static CodeBlock closed(String text, int start, int content, String language) {
        int line = content;
        while (line < text.length()) {
            int next = after(text, line);
            if (text.startsWith(FENCE, line) && text.substring(line + FENCE.length(), next - 1).isBlank()) {
                return new CodeBlock(language, text.substring(content, line), start, next - 1);
            }
            line = next;
        }
        return null;
    }

    /** Where the next line starts, or the length plus one when this is the last. */
    private static int after(String text, int from) {
        int end = text.indexOf('\n', from);
        return (end < 0 ? text.length() : end) + 1;
    }
}
