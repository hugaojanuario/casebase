package dev.casebase.knowledge.domain.supportcase.service;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import dev.casebase.knowledge.domain.supportcase.dtos.CaseQueryDto;
import dev.casebase.knowledge.domain.supportcase.dtos.CaseRequestDto;
import dev.casebase.knowledge.domain.supportcase.enums.Stack;
import org.springframework.stereotype.Component;

/** Reads the full report of a ticket, with a table of fields and numbered sections. See docs/case-format.md. */
@Component
public class TicketReportParser {

    private enum Section {
        SUMMARY("resumo"),
        PROBLEM("problema relatado"),
        CONTEXT("contexto tecnico"),
        INVESTIGATION("linha de raciocinio"),
        ROOT_CAUSE("causa raiz"),
        DECISIONS("decisoes"),
        QUERIES("queries"),
        CHANGES("alteracoes realizadas"),
        DEPLOY("deploy"),
        VALIDATION("validacao"),
        PENDING("pendencias"),
        REOPENED("se o chamado voltar"),
        GLOSSARY("glossario"),
        INSTRUCTIONS("instrucoes para o claude"),
        OTHER("");

        private final String start;

        Section(String start) {
            this.start = start;
        }

        static Section from(String heading) {
            String key = FreeFormCaseParser.plain(heading).replaceFirst("^[\\d.)\\s]+", "");
            for (Section section : values()) {
                if (key.startsWith(section.start)) {
                    return section;
                }
            }
            return OTHER;
        }
    }

    private static final int MAX_NAME = 120;
    private static final Pattern TITLE = Pattern.compile("(?i)chamado\\s+(\\S+)\\s*(?:[—–:-]\\s*(.+))?");
    private static final Pattern ROW = Pattern.compile("(?m)^\\|([^|\\n]+)\\|(.*)\\|[ \\t]*$");
    private static final Pattern EMPTY = Pattern.compile("(?i)[\\s*_>-]*+(?:nao se aplica|nao identificad[oa](?: na sessao)?"
        + "|sem gmud nesta sessao|n/?a)?[\\s*_.-]*");
    private static final Pattern DISCARDED = Pattern.compile("(?m)^###[ \\t]++.*(?:n[ãa]o funcion|descartad).*$",
        Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    private static final Pattern CODE_BLOCK = Pattern.compile("```[ \\t]*+(\\w*+)[^\\n]*+");
    private static final Pattern SQL = Pattern.compile("(?i)(?:\\w*sql|oracle|postgres\\w*)");
    private static final Pattern STATEMENT = Pattern.compile("(?i)\\s*(?:select|with|insert|update|delete|merge)\\s");
    private static final Pattern RESULT = Pattern.compile("(?is)\\A[\\s*_-]*resultado"
        + "(?:[^\\n]*:\\**\\s*```.*?\\n```|.*?(?=\\n[ \\t]*\\n|\\n```|\\z))");
    private static final Pattern OPEN = Pattern.compile("aguard|penden|paliativ|nao resolvid");
    private static final Pattern DATE = Pattern.compile("(\\d{4})-(\\d{2})-(\\d{2})|(\\d{1,2})/(\\d{1,2})/(\\d{4})");

    /** Null when the text is not a ticket report. */
    public CaseRequestDto parse(String markdown) {
        String text = CaseMarkdownParser.normalize(markdown);
        Report report = read(text);
        if (!report.sections().containsKey(Section.PROBLEM) || !report.sections().containsKey(Section.ROOT_CAUSE)) {
            return null;
        }
        Map<String, String> fields = fields(report.header());
        Matcher heading = TITLE.matcher(report.title());
        boolean numbered = heading.matches();
        String ticket = numbered ? heading.group(1) : fields.get("chamado");
        String title = numbered && heading.group(2) != null ? heading.group(2).strip() : report.title();
        String[] system = system(fields);
        List<Stack> stack = FreeFormCaseParser.stackOf(text);
        String status = fields.get("status final");
        boolean solved = status == null || !OPEN.matcher(FreeFormCaseParser.plain(status)).find();

        List<String> tags = new ArrayList<>();
        if (fields.get("gmud") != null) {
            tags.add("GMUD " + fields.get("gmud"));
        }
        if (!solved) {
            tags.add(status);
        }
        String[] queries = report.get(Section.QUERIES) == null ? new String[] {""}
            : DISCARDED.split(report.get(Section.QUERIES), 2);
        List<String> commands = new ArrayList<>();
        List<CaseQueryDto> sql = queries(queries[0], stack, commands);

        String symptom = join(report.get(Section.PROBLEM), titled("Resumo", report.get(Section.SUMMARY)));
        String solution = join(solved ? null : "Status: " + status, report.get(Section.CHANGES),
            titled("Decisões", report.get(Section.DECISIONS)), titled("Deploy", report.get(Section.DEPLOY)),
            titled("Validação", report.get(Section.VALIDATION)));
        String lessons = join(titled("Se o chamado voltar", report.get(Section.REOPENED)),
            titled("Pendências e riscos", report.get(Section.PENDING)),
            titled("Contexto técnico", report.get(Section.CONTEXT)),
            titled("Investigação, com o que foi descartado", report.get(Section.INVESTIGATION)),
            titled("Comandos", join(commands.toArray(String[]::new))),
            titled("Não funcionou", queries.length > 1 ? value(queries[1]) : null),
            titled("Instruções para retomar", report.get(Section.INSTRUCTIONS)),
            titled("Glossário", report.get(Section.GLOSSARY)), report.get(Section.OTHER));
        return new CaseRequestDto(ticket == null ? null : reference(ticket), system[0], system[1], stack, tags,
            date(fields.get("data")), FreeFormCaseParser.shorten(title), symptom == null ? title : symptom,
            report.get(Section.ROOT_CAUSE), solution == null ? "Nenhuma alteração registrada." : solution,
            files(report.get(Section.CHANGES)), sql, lessons);
    }

    private record Report(String title, String header, Map<Section, StringBuilder> sections) {

        String get(Section section) {
            StringBuilder content = sections.get(section);
            return content == null ? null : value(content.toString());
        }
    }

    private static Report read(String text) {
        String title = "";
        StringBuilder header = new StringBuilder();
        Section current = null;
        boolean fenced = false;
        Map<Section, StringBuilder> sections = new EnumMap<>(Section.class);
        for (String line : text.split("\n")) {
            if (line.startsWith("```")) {
                fenced = !fenced;
            }
            if (!fenced && title.isEmpty() && line.startsWith("# ")) {
                title = line.substring(2).strip();
            } else if (!fenced && line.startsWith("## ")) {
                current = Section.from(line.substring(3));
                StringBuilder content = sections.computeIfAbsent(current, s -> new StringBuilder());
                if (current == Section.OTHER) {
                    content.append('\n').append(line).append('\n');
                }
            } else {
                (current == null ? header : sections.get(current)).append(line).append('\n');
            }
        }
        return new Report(title, header.toString(), sections);
    }

    private static Map<String, String> fields(String header) {
        Map<String, String> fields = new HashMap<>();
        Matcher row = ROW.matcher(header);
        while (row.find()) {
            String value = value(row.group(2).replace("`", ""));
            if (value != null) {
                fields.put(FreeFormCaseParser.plain(row.group(1)).replace("*", "").strip(), value);
            }
        }
        return fields;
    }

    /** The template asks to write "Não se aplica" in what is empty: that must not be found by the search. */
    private static String value(String text) {
        return EMPTY.matcher(FreeFormCaseParser.plain(text)).matches() ? null : text.strip();
    }

    private static String[] system(Map<String, String> fields) {
        String[] parts = fields.getOrDefault("sistema / modulo", "").split("/", 2);
        String system = value(parts[0]);
        String module = parts.length > 1 ? value(parts[1]) : null;
        if (system == null || system.length() > MAX_NAME) {
            return new String[2];
        }
        return new String[] {system, module == null || module.length() > MAX_NAME ? null : module};
    }

    static String reference(String ticket) {
        return FreeFormCaseParser.reference(ticket.strip().replaceFirst("^#", ""));
    }

    private static LocalDate date(String text) {
        Matcher m = DATE.matcher(text == null ? "" : text);
        if (!m.find()) {
            return null;
        }
        try {
            return m.group(1) != null
                ? LocalDate.of(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)), Integer.parseInt(m.group(3)))
                : LocalDate.of(Integer.parseInt(m.group(6)), Integer.parseInt(m.group(5)), Integer.parseInt(m.group(4)));
        } catch (DateTimeException e) {
            return null;
        }
    }

    /** The purpose comes before each block and the result after it. What is not SQL goes to the commands. */
    private static List<CaseQueryDto> queries(String section, List<Stack> stack, List<String> commands) {
        List<CaseQueryDto> queries = new ArrayList<>();
        Matcher result = RESULT.matcher(section);
        int start = 0;
        CodeBlock block;
        while ((block = CodeBlock.next(section, start, CODE_BLOCK)) != null) {
            String purpose = value(section.substring(start, block.start()).replaceFirst("(?m)^###.*$", ""));
            String after = result.region(block.end(), section.length()).find() ? value(result.group()) : null;
            start = after == null ? block.end() : result.end();
            if (!block.content().isBlank() && (SQL.matcher(block.language()).matches()
                    || block.language().isEmpty() && STATEMENT.matcher(block.content()).lookingAt())) {
                queries.add(new CaseQueryDto(CaseMarkdownParser.dialect(block.language(), stack), block.content().strip(),
                    join(purpose, after)));
            } else {
                commands.add(join(purpose, section.substring(block.start(), block.end()), after));
            }
        }
        String rest = value(section.substring(start).replaceFirst("(?m)^###.*$", ""));
        if (rest != null) {
            commands.add(rest);
        }
        return queries;
    }

    /** The text often repeats only the name of a file whose path was already given. */
    private static List<String> files(String changes) {
        List<String> files = FreeFormCaseParser.files(changes);
        return files.stream().filter(f -> files.stream().noneMatch(other -> other.endsWith("/" + f))).toList();
    }

    private static String titled(String title, String text) {
        return text == null ? null : "### " + title + "\n" + text;
    }

    private static String join(String... parts) {
        List<String> present = Arrays.stream(parts).filter(Objects::nonNull).toList();
        return present.isEmpty() ? null : String.join("\n\n", present);
    }
}
