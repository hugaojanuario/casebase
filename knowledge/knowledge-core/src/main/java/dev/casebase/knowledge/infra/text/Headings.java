package dev.casebase.knowledge.infra.text;

public final class Headings {

    private Headings() {
    }

    /** The text of a Markdown heading without the optional closing: "Title ##" is "Title". */
    public static String text(String heading) {
        String text = heading.strip();
        int end = text.length();
        while (end > 0 && text.charAt(end - 1) == '#') {
            end--;
        }
        String open = text.substring(0, end).strip();
        return open.isEmpty() ? text : open;
    }
}
