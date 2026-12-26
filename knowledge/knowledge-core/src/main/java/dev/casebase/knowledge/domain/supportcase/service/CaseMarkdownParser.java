package dev.casebase.knowledge.domain.supportcase.service;

import java.text.Normalizer;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import dev.casebase.knowledge.domain.supportcase.dtos.CaseQueryDto;
import dev.casebase.knowledge.domain.supportcase.dtos.CaseRequestDto;
import dev.casebase.knowledge.domain.supportcase.enums.Stack;
import dev.casebase.knowledge.domain.tableschema.enums.DatabaseKind;
import dev.casebase.commons.exception.BusinessRuleException;
import org.springframework.stereotype.Component;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.error.YAMLException;

/** Reads the format described in docs/case-format.md. */
@Component
public class CaseMarkdownParser {

    private enum Section {
        SYMPTOM, ROOT_CAUSE, SOLUTION, FILES, QUERIES, LESSONS;

        static Section from(String heading) {
            String key = Normalizer.normalize(heading, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT).strip();
            return switch (key) {
                case "sintoma", "symptom" -> SYMPTOM;
                case "causa raiz", "root cause" -> ROOT_CAUSE;
                case "solucao", "solution" -> SOLUTION;
                case "arquivos alterados", "changed files" -> FILES;
                case "queries", "consultas" -> QUERIES;
                case "licoes", "lessons" -> LESSONS;
                default -> null;
            };
        }
    }

    static final Pattern FRONT_MATTER = Pattern.compile("\\A---\\n(.*?)\\n---[ \\t]*(?:\\n|\\z)", Pattern.DOTALL);
    private static final Pattern SQL_BLOCK = Pattern.compile("```[ \\t]*+(\\w*+)[ \\t]*+");
    private static final Pattern LIST_ITEM = Pattern.compile("(?m)^[ \\t]*+[-*][ \\t]++`?+([^`\\n]++)`?+[ \\t]*+$");

    public CaseRequestDto parse(String markdown) {
        String text = normalize(markdown);
        Matcher front = FRONT_MATTER.matcher(text);
        if (!front.find()) {
            throw new BusinessRuleException("Case must start with a front matter block between --- lines.");
        }
        Map<?, ?> meta = metadata(front.group(1));
        Body body = body(text.substring(front.end()));
        List<Stack> stack = Stack.parse(strings(meta.get("stack")));

        return new CaseRequestDto(string(meta.get("id")), string(meta.get("system")), string(meta.get("module")), stack,
            strings(meta.get("tags")), date(meta.get("resolved_at")), required(body.title(), "title (# heading)"),
            required(body.get(Section.SYMPTOM), "Symptom"), body.get(Section.ROOT_CAUSE),
            required(body.get(Section.SOLUTION), "Solution"), files(body.get(Section.FILES)),
            queries(body.get(Section.QUERIES), stack), body.get(Section.LESSONS));
    }

    static String normalize(String markdown) {
        return markdown.replace("\uFEFF", "").replace("\r\n", "\n").strip();
    }

    private record Body(String title, Map<Section, StringBuilder> sections) {

        String get(Section section) {
            StringBuilder content = sections.get(section);
            return content == null || content.toString().isBlank() ? null : content.toString().strip();
        }
    }

    private static Body body(String text) {
        String title = null;
        Section current = null;
        boolean fenced = false;
        Map<Section, StringBuilder> sections = new EnumMap<>(Section.class);
        for (String line : text.split("\n")) {
            if (line.startsWith("```")) {
                fenced = !fenced;
            }
            if (!fenced && title == null && line.startsWith("# ")) {
                title = line.substring(2).strip();
            } else if (!fenced && line.startsWith("## ")) {
                current = Section.from(line.substring(3));
            } else if (current != null) {
                sections.computeIfAbsent(current, s -> new StringBuilder()).append(line).append('\n');
            }
        }
        return new Body(title, sections);
    }

    static Map<?, ?> metadata(String yaml) {
        LoaderOptions options = new LoaderOptions();
        options.setMaxAliasesForCollections(0); // a few lines of nested aliases become gigabytes of text
        try {
            Object value = new Yaml(new SafeConstructor(options)).load(yaml);
            if (value instanceof Map<?, ?> map) {
                return map;
            }
        } catch (YAMLException e) {
            throw new BusinessRuleException("Invalid front matter: " + e.getMessage());
        }
        throw new BusinessRuleException("Front matter must be a list of key: value pairs.");
    }

    private static List<String> files(String section) {
        List<String> files = new ArrayList<>();
        if (section != null) {
            Matcher m = LIST_ITEM.matcher(section);
            while (m.find()) {
                files.add(m.group(1).strip());
            }
        }
        return files;
    }

    static List<CaseQueryDto> queries(String section, List<Stack> stack) {
        List<CaseQueryDto> queries = new ArrayList<>();
        if (section != null) {
            int previousEnd = 0;
            CodeBlock block;
            while ((block = CodeBlock.next(section, previousEnd, SQL_BLOCK)) != null) {
                String description = section.substring(previousEnd, block.start()).strip();
                previousEnd = block.end();
                if (!block.content().isBlank()) {
                    queries.add(new CaseQueryDto(dialect(block.language(), stack), block.content().strip(),
                        description.isEmpty() ? null : description));
                }
            }
        }
        return queries;
    }

    static DatabaseKind dialect(String language, List<Stack> stack) {
        DatabaseKind named = dialect(Stack.from(language));
        if (named != null) {
            return named;
        }
        List<DatabaseKind> databases = stack.stream().map(CaseMarkdownParser::dialect)
            .filter(java.util.Objects::nonNull).toList();
        return databases.size() == 1 ? databases.getFirst() : null;
    }

    private static DatabaseKind dialect(Stack stack) {
        return switch (stack) {
            case ORACLE -> DatabaseKind.ORACLE;
            case SQLSERVER -> DatabaseKind.SQLSERVER;
            case POSTGRES -> DatabaseKind.POSTGRES;
            case null, default -> null;
        };
    }

    private static String required(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new BusinessRuleException("Missing section: " + name);
        }
        return value;
    }

    static String string(Object value) {
        return value == null || value.toString().isBlank() ? null : value.toString().strip();
    }

    static List<String> strings(Object value) {
        return switch (value) {
            case null -> List.of();
            case Collection<?> c -> c.stream().filter(v -> v != null && !v.toString().isBlank())
                .map(v -> v.toString().strip()).toList();
            default -> List.of(value.toString().strip());
        };
    }

    static LocalDate date(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Date date) {
            return date.toInstant().atZone(ZoneOffset.UTC).toLocalDate();
        }
        try {
            return LocalDate.parse(value.toString().strip());
        } catch (DateTimeParseException e) {
            throw new BusinessRuleException("resolved_at must be yyyy-MM-dd: " + value);
        }
    }
}
