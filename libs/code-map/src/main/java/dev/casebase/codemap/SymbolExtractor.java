package dev.casebase.codemap;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Regular expressions instead of a parser per language: names only need to be good enough to be searched. */
public class SymbolExtractor {

    private static final int MAX_SYMBOLS = 60;
    private static final int MAX_SUMMARY = 300;
    private static final int MAX_DOC = 10_000;
    private static final Set<String> KEYWORDS = Set.of("if", "for", "while", "switch", "catch", "return", "new", "else",
        "constructor", "function", "super", "synchronized", "try");

    private static final Map<String, String> LANGUAGES = Map.of("java", "java", "ts", "typescript",
        "js", "javascript", "php", "php", "sql", "sql", "pks", "sql", "pkb", "sql", "prc", "sql");
    private static final Pattern SKIPPED = Pattern.compile(
        "(^|/)(tests?|__tests__|testsuite|testing|demo|node_modules|vendor|dist|build|target)/|\\.(spec|test|d)\\.ts$|"
            + "(Test|Tests|IT)\\.java$|Test\\.php$|\\.min\\.");
    private static final Pattern SKIPPED_DOCUMENT = Pattern.compile("(?i)(^|/)(node_modules|vendor|dist|build|target)/"
        + "|(^|/)(license|changelog|code_of_conduct)[^/]*$");

    // Anyone with a commit in a repository writes this text: repetitions have a maximum, or a crafted file would stop the
    // worker with quadratic time or a stack overflow.
    private static final Pattern TYPES = Pattern.compile(
        "(?m)^[ \\t]*(?:(?:export|default|public|protected|private|abstract|final|static|sealed|readonly)\\s++){0,8}"
            + "(?:class|interface|enum|record|trait|@interface)\\s+(\\w+)");
    private static final Pattern SCRIPT_METHODS = Pattern.compile(
        "(?m)^(?:[ \\t]+(?:(?:public|protected|private|static|async|override|readonly)\\s++){0,8}"
            + "(\\w+)\\s*\\([^)]{0,2000}+\\)\\s*(?::[^{;=]{1,500}+)?\\{|(?:export\\s+)?(?:async\\s+)?function\\s+(\\w+))");
    private static final Map<String, Pattern> METHODS = Map.of(
        "java", Pattern.compile("(?m)^[ \\t]+(?:(?:public|protected|private|static|final|abstract|default|synchronized)\\s++){1,8}"
            + "(?:<[^>]{1,300}+>\\s++)?[\\w.<>\\[\\], ?]{1,300}\\s{1,100}(\\w+)\\s*\\("),
        "typescript", SCRIPT_METHODS, "javascript", SCRIPT_METHODS,
        "php", Pattern.compile("(?m)^[ \\t]*(?:(?:public|protected|private|static|final|abstract)\\s++){0,8}function\\s+&?(\\w+)"),
        "sql", Pattern.compile("(?im)^[ \\t]*(?:create\\s+(?:or\\s+(?:replace|alter)\\s+)?(?:(?:non)?editionable\\s+)?"
            + "(?:table|view|package\\s+body|package|trigger|procedure|function|proc)|procedure|function)\\s+"
            + "(?:if\\s+not\\s+exists\\s+)?(?:[\\w\"\\[\\]$#]+\\.)?[\"\\[]?([\\w$#]+)"));

    public boolean accepts(String path) {
        return LANGUAGES.containsKey(extension(path)) && !SKIPPED.matcher(path).find();
    }

    public boolean isDocument(String path) {
        return extension(path).equalsIgnoreCase("md") && !SKIPPED_DOCUMENT.matcher(path).find();
    }

    public SourceFile extract(String path, String source) {
        String language = LANGUAGES.get(extension(path));
        Set<String> symbols = new LinkedHashSet<>();
        Matcher types = TYPES.matcher(source);
        int firstType = -1;
        while (types.find()) {
            firstType = firstType < 0 ? types.start() : firstType;
            symbols.add(types.group(1));
        }
        Matcher methods = METHODS.get(language).matcher(source);
        while (methods.find() && symbols.size() < MAX_SYMBOLS) {
            String name = methods.group(1) != null ? methods.group(1) : methods.group(2);
            if (!KEYWORDS.contains(name)) {
                symbols.add(name);
            }
        }
        return new SourceFile(path, language, List.copyOf(symbols), summary(source, firstType));
    }

    /** The doc comment closest to the first type; license headers come earlier and are ignored. */
    private static String summary(String source, int firstType) {
        if (firstType < 0) {
            return null;
        }
        String last = lastDoc(source.substring(0, firstType));
        if (last == null || last.length() > MAX_DOC) {
            return null;
        }
        String text = last.replaceAll("(?m)^\\s*\\*\\s?", "").replaceAll("(?m)^\\s*@.*$", "").replaceAll("<[^>]+>", "")
            .replaceAll("\\s+", " ").strip();
        if (text.isEmpty() || text.toLowerCase().contains("license") || text.toLowerCase().contains("copyright")) {
            return null;
        }
        return text.length() > MAX_SUMMARY ? text.substring(0, MAX_SUMMARY) : text;
    }

    private static String lastDoc(String source) {
        String last = null;
        int start = source.indexOf("/**");
        while (start >= 0) {
            int end = source.indexOf("*/", start + 3);
            if (end < 0) {
                break;
            }
            last = source.substring(start + 3, end);
            start = source.indexOf("/**", end + 2);
        }
        return last;
    }

    private static String extension(String path) {
        return path.substring(path.lastIndexOf('.') + 1);
    }
}
