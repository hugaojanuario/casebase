package dev.casebase.knowledge.domain.supportcase.service;

import java.text.Normalizer;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import dev.casebase.commons.exception.BusinessRuleException;
import dev.casebase.knowledge.domain.supportcase.dtos.CaseQueryDto;
import dev.casebase.knowledge.domain.supportcase.dtos.CaseRequestDto;
import dev.casebase.knowledge.domain.supportcase.enums.Stack;
import dev.casebase.knowledge.infra.text.Headings;
import org.springframework.stereotype.Component;

/**
 * Reads notes that were not written in the case format. It guesses the role of each heading, and whatever it does not
 * recognize goes to the lessons, so no text is lost.
 */
@Component
public class FreeFormCaseParser {

    private enum Section {
        FILES("arquivos?|files?"),
        QUERIES("quer(?:y|ies)|consultas?|sqls?|scripts?"),
        SOLUTION("soluc\\w*|solution|correc\\w*|corrig\\w*|resoluc\\w*|resolvid\\w*|fix|ajustes?|implementac\\w*"
            + "|alterac\\w*|o que foi (?:feito|alterado|mudado)"),
        ROOT_CAUSE("causas?|cause|diagnosti\\w*|analis\\w*|analysis|investigac\\w*|motivo"),
        LESSONS("lic(?:ao|oes)|lessons?|observac\\w*|aprendizados?|pendencias?|riscos?"),
        SYMPTOM("sintomas?|symptoms?|problemas?|problem|erros?|error|descric\\w*|description|chamado|relato|contexto"
            + "|cenario|resumo");

        private final Pattern names;

        Section(String names) {
            this.names = Pattern.compile("\\b(?:" + names + ")\\b");
        }

        /** The order of the constants matters: "causa do erro" is a cause, not a symptom. */
        static Section from(String heading) {
            String key = plain(heading);
            for (Section section : values()) {
                if (section.names.matcher(key).find()) {
                    return section;
                }
            }
            return null;
        }
    }

    private static final int MAX_TITLE = 500;
    private static final int MAX_REF = 200;
    private static final Pattern HEADING = Pattern.compile("(#{1,6})[ \\t]++(.+)");
    private static final Pattern BOLD_HEADING = Pattern.compile("(?:\\*\\*|__)([^*_]{2,80}?):?(?:\\*\\*|__):?[ \\t]*");
    private static final int BOLD_LEVEL = 7;
    private static final Pattern FILE = Pattern.compile("(?:[\\w.@-]+[/\\\\])*[\\w.@-]+\\.(?:java|kt|php|ts|js|html|s?css|sql"
        + "|pks|pkb|prc|xml|ya?ml|properties|json|twig|sh|cs|py|go)\\b");
    /** No path is this long, and looking for files inside such a word would take quadratic time. */
    private static final Pattern LONG_WORD = Pattern.compile("(?<![\\w.@/\\\\-])[\\w.@/\\\\-]{501,}+");
    private static final Map<Stack, Pattern> STACKS = stacks();

    public CaseRequestDto parse(String markdown, String name) {
        String text = CaseMarkdownParser.normalize(markdown);
        Map<?, ?> meta = Map.of();
        Matcher front = CaseMarkdownParser.FRONT_MATTER.matcher(text);
        if (front.find()) {
            try {
                meta = CaseMarkdownParser.metadata(front.group(1));
                text = text.substring(front.end()).strip();
            } catch (BusinessRuleException e) {
                meta = Map.of();
            }
        }
        if (text.isBlank()) {
            throw new BusinessRuleException("Case is empty.");
        }
        Notes notes = read(text);
        String title = shorten(notes.title() == null ? titleFrom(name) : notes.title());
        List<Stack> stack = Stack.parse(CaseMarkdownParser.strings(meta.get("stack")));
        if (stack.isEmpty()) {
            stack = stackOf(text);
        }
        List<CaseQueryDto> queries = CaseMarkdownParser.queries(notes.get(Section.QUERIES), stack);
        String symptom = notes.get(Section.SYMPTOM);
        String solution = notes.get(Section.SOLUTION);
        String id = CaseMarkdownParser.string(meta.get("id"));
        return new CaseRequestDto(reference(id == null ? name : id), CaseMarkdownParser.string(meta.get("system")),
            CaseMarkdownParser.string(meta.get("module")), stack, CaseMarkdownParser.strings(meta.get("tags")),
            date(meta.get("resolved_at")), title, symptom == null ? title : symptom, notes.get(Section.ROOT_CAUSE),
            solution == null ? text : solution, files(notes.get(Section.FILES)), queries, lessons(notes, queries));
    }

    private record Notes(String title, Map<Section, StringBuilder> sections) {

        String get(Section section) {
            StringBuilder content = sections.get(section);
            return content == null || content.toString().isBlank() ? null : content.toString().strip();
        }
    }

    private static Notes read(String text) {
        String title = null;
        Section current = Section.SYMPTOM;
        int level = 0;
        boolean fenced = false;
        Map<Section, StringBuilder> sections = new EnumMap<>(Section.class);
        for (String line : text.split("\n")) {
            if (line.startsWith("```")) {
                fenced = !fenced;
            }
            Matcher heading = HEADING.matcher(line);
            Matcher bold = BOLD_HEADING.matcher(line);
            boolean marked = !fenced && heading.matches();
            if (marked || !fenced && bold.matches()) {
                String name = marked ? Headings.text(heading.group(2)) : bold.group(1);
                int newLevel = marked ? heading.group(1).length() : BOLD_LEVEL;
                if (title == null && newLevel == 1) {
                    title = name.replaceAll("[*`_]{2,}|`", "").strip();
                    continue;
                }
                Section section = Section.from(name);
                if (section != null) {
                    current = section;
                    level = newLevel;
                    continue;
                }
                if (newLevel <= level || level == 0 && marked) {
                    current = Section.LESSONS;
                    level = newLevel;
                }
            }
            sections.computeIfAbsent(current, s -> new StringBuilder()).append(line).append('\n');
        }
        return new Notes(title, sections);
    }

    /** Files and queries are kept as lists, so what was written around them would disappear. */
    private static String lessons(Notes notes, List<CaseQueryDto> queries) {
        List<String> parts = new ArrayList<>();
        String lessons = notes.get(Section.LESSONS);
        if (lessons != null) {
            parts.add(lessons);
        }
        String files = notes.get(Section.FILES);
        if (files != null && FILE.matcher(withoutLongWords(files)).replaceAll("").chars().anyMatch(Character::isLetter)) {
            parts.add(files);
        }
        String sql = notes.get(Section.QUERIES);
        if (sql != null && queries.isEmpty()) {
            parts.add(sql);
        }
        return parts.isEmpty() ? null : String.join("\n\n", parts);
    }

    static List<String> files(String section) {
        Set<String> files = new LinkedHashSet<>();
        if (section != null) {
            Matcher m = FILE.matcher(withoutLongWords(section));
            while (m.find()) {
                files.add(m.group().replace('\\', '/'));
            }
        }
        return List.copyOf(files);
    }

    private static String withoutLongWords(String text) {
        return LONG_WORD.matcher(text).replaceAll("x");
    }

    static List<Stack> stackOf(String text) {
        String key = plain(text);
        return STACKS.entrySet().stream().filter(e -> e.getValue().matcher(key).find()).map(Map.Entry::getKey).toList();
    }

    private static Map<Stack, Pattern> stacks() {
        Map<Stack, Pattern> stacks = new EnumMap<>(Stack.class);
        stacks.put(Stack.JAVA, Pattern.compile("\\b(?:java|spring|hibernate|maven)\\b"));
        stacks.put(Stack.ANGULAR, Pattern.compile("\\b(?:angular|typescript|rxjs|component\\.ts)\\b"));
        stacks.put(Stack.PHP, Pattern.compile("\\b(?:php|symfony|laravel|composer)\\b"));
        stacks.put(Stack.ORACLE, Pattern.compile("\\b(?:oracle|pl/?sql|ora-\\d{4,5})\\b"));
        stacks.put(Stack.SQLSERVER, Pattern.compile("\\b(?:sql ?server|mssql|t-?sql)\\b"));
        stacks.put(Stack.POSTGRES, Pattern.compile("\\b(?:postgres|postgresql|psql)\\b"));
        return stacks;
    }

    /** The path of the file becomes the reference, so importing the folder again updates the cases. */
    static String reference(String name) {
        String clean = Normalizer.normalize(name, Normalizer.Form.NFD).replaceAll("\\p{M}", "").replace('\\', '/')
            .replaceFirst("(?i)\\.(?:md|markdown|txt)$", "").replaceAll("[^\\w./#-]+", "-").replaceAll("^[./-]+|-+$", "");
        if (clean.isEmpty()) {
            throw new BusinessRuleException("The file needs a name.");
        }
        return clean.length() > MAX_REF ? clean.substring(clean.length() - MAX_REF) : clean;
    }

    private static String titleFrom(String name) {
        String file = name.substring(Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\')) + 1);
        String title = file.replaceFirst("\\.\\w+$", "").replaceAll("[_-]+", " ").strip();
        return title.isEmpty() ? file : title;
    }

    static String shorten(String title) {
        return title.length() > MAX_TITLE ? title.substring(0, MAX_TITLE) : title;
    }

    private static LocalDate date(Object value) {
        try {
            return CaseMarkdownParser.date(value);
        } catch (BusinessRuleException e) {
            return null;
        }
    }

    static String plain(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }
}
