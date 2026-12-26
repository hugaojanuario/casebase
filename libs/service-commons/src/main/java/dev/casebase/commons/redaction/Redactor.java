package dev.casebase.commons.redaction;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Redactor {

    private static final Predicate<String> ALWAYS = s -> true;

    private record Rule(Pattern pattern, String replacement, Predicate<String> applies) {

        Rule(String pattern, String replacement) {
            this(Pattern.compile(pattern), replacement, ALWAYS);
        }
    }

    // Order matters: connection strings and tokens go first because they may contain e-mails, IPs or passwords.
    // The text comes from anyone who writes a ticket, so no rule may scan the rest of it again from each position: runs
    // are possessive, start only at their beginning or have a maximum length.
    private static final List<Rule> DEFAULT_RULES = List.of(
        new Rule("(?s)-----BEGIN [A-Z ]*PRIVATE KEY-----.{0,8000}?-----END [A-Z ]*PRIVATE KEY-----", "[TOKEN]"),
        new Rule("(?i)\\bjdbc:[^\\s\"'`<>]+", "[CONNECTION_STRING]"),
        new Rule("(?i)\\b(?:postgres(?:ql)?|mysql|mariadb|mongodb(?:\\+srv)?|rediss?|amqps?|sqlserver|oracle)"
            + "://[^\\s\"'`<>]+", "[CONNECTION_STRING]"),
        new Rule("(?i)\\b(?:server|data source)\\s*=[^\\n\"'`;]{1,500}+;[^\\n\"'`]*", "[CONNECTION_STRING]"),
        new Rule("(?i)(\\b[a-z][a-z0-9+.-]{0,30}://)[^\\s/@:]+:[^\\s/@]+@", "$1[SECRET]@"),
        new Rule("(?<![\\w-])(?=[\\w-]++\\.[\\w-]++\\.)([\\w-]*?)\\beyJ[\\w-]++\\.[\\w-]++\\.[\\w-]*", "$1[TOKEN]"),
        new Rule("\\b(?:gh[pousr]_\\w{20,}|github_pat_\\w{20,}|(?:AKIA|ASIA)[A-Z0-9]{16}|xox[abprs]-[\\w-]{10,}"
            + "|sk-[\\w-]{20,}|AIza[\\w-]{35})", "[TOKEN]"),
        new Rule("(?i)\\b(bearer|basic)\\s+[\\w.~+/-]{12,}=*", "$1 [TOKEN]"),
        new Rule("(?i)(?<![\\w-])((?=[\\w-]*(?:password|passwd|pwd|senha|secret|token|api[_-]?key|access[_-]?key))[\\w-]++[\"']?"
            + "\\s*(?:=>|[:=])\\s*)(?!\\[)(?:\"[^\"\\n]*\"|'[^'\\n]*'|[^\\s,;&\"')]+)", "$1[SECRET]"),
        new Rule("(?:\\G|(?<![\\w.%+-]))([.%+-]*+)[\\w.%+-]++@[\\w-]+\\.[\\w-][\\w.-]*(?<=\\w)", "$1[EMAIL]"),
        new Rule("(?i)\\b[a-z0-9]{2}\\.[a-z0-9]{3}\\.[a-z0-9]{3}/[a-z0-9]{4}-\\d{2}\\b", "[CNPJ]"),
        new Rule("\\b\\d{3}\\.\\d{3}\\.\\d{3}-\\d{2}\\b", "[CPF]"),
        new Rule(Pattern.compile("(?<![\\w.])\\d{14}(?![\\w.])"), "[CNPJ]", Redactor::isCnpj),
        new Rule(Pattern.compile("(?<![\\w.])\\d{11}(?![\\w.])"), "[CPF]", Redactor::isCpf),
        new Rule("(?<![\\w.])(?:(?:25[0-5]|2[0-4]\\d|1?\\d?\\d)\\.){3}(?:25[0-5]|2[0-4]\\d|1?\\d?\\d)(?![\\w.]*\\d)",
            "[IP]"),
        new Rule("(?i)\\b(?:[0-9a-f]{1,4}:){7}[0-9a-f]{1,4}\\b", "[IP]"));

    private final List<Rule> rules;

    public Redactor(RedactionProperties properties) {
        List<Rule> all = new ArrayList<>();
        properties.terms().stream()
            .map(String::strip)
            .filter(t -> !t.isEmpty())
            .sorted(Comparator.comparingInt(String::length).reversed())
            .map(t -> new Rule(Pattern.compile(Pattern.quote(t), Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE),
                "[REDACTED]", ALWAYS))
            .forEach(all::add);
        properties.rules().forEach(r -> all.add(new Rule(r.pattern(), r.replacement())));
        all.addAll(DEFAULT_RULES);
        this.rules = List.copyOf(all);
    }

    public String redact(String text) {
        if (text == null || text.isBlank()) {
            return text;
        }
        String result = text;
        for (Rule rule : rules) {
            Matcher matcher = rule.pattern().matcher(result);
            StringBuilder sb = new StringBuilder();
            while (matcher.find()) {
                matcher.appendReplacement(sb, rule.applies().test(matcher.group()) ? rule.replacement()
                    : Matcher.quoteReplacement(matcher.group()));
            }
            result = matcher.appendTail(sb).toString();
        }
        return result;
    }

    public List<String> redact(List<String> texts) {
        return texts == null ? List.of() : texts.stream().map(this::redact).toList();
    }

    private static boolean isCpf(String digits) {
        return digits.chars().distinct().count() > 1
            && checkDigit(digits, 9, 11) == digits.charAt(9) - '0'
            && checkDigit(digits, 10, 11) == digits.charAt(10) - '0';
    }

    private static boolean isCnpj(String digits) {
        return digits.chars().distinct().count() > 1
            && checkDigit(digits, 12, 9) == digits.charAt(12) - '0'
            && checkDigit(digits, 13, 9) == digits.charAt(13) - '0';
    }

    private static int checkDigit(String digits, int length, int maxWeight) {
        int sum = 0;
        int weight = 2;
        for (int i = length - 1; i >= 0; i--) {
            sum += (digits.charAt(i) - '0') * weight;
            weight = weight == maxWeight ? 2 : weight + 1;
        }
        int rest = sum % 11;
        return rest < 2 ? 0 : 11 - rest;
    }
}
