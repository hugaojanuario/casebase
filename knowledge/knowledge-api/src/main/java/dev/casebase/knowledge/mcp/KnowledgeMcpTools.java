package dev.casebase.knowledge.mcp;

import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

import dev.casebase.knowledge.domain.codefile.dtos.CodeContentDto;
import dev.casebase.knowledge.domain.codefile.dtos.CodeSearchResultDto;
import dev.casebase.knowledge.domain.codefile.service.CodeFileService;
import dev.casebase.knowledge.domain.document.dtos.DocumentResponseDto;
import dev.casebase.knowledge.domain.document.dtos.DocumentSearchResultDto;
import dev.casebase.knowledge.domain.document.dtos.DocumentSummaryDto;
import dev.casebase.knowledge.domain.document.service.DocumentService;
import dev.casebase.knowledge.domain.module.dtos.ModuleContextDto;
import dev.casebase.knowledge.domain.module.service.ModuleContextService;
import dev.casebase.knowledge.domain.savedquery.dtos.SavedQueryResponseDto;
import dev.casebase.knowledge.domain.savedquery.service.SavedQueryService;
import dev.casebase.knowledge.domain.search.dtos.CaseSearchResultDto;
import dev.casebase.knowledge.domain.search.enums.SearchMode;
import dev.casebase.knowledge.domain.search.service.CaseSearchService;
import dev.casebase.knowledge.domain.search.service.CodeSearchService;
import dev.casebase.knowledge.domain.search.service.DocumentSearchService;
import dev.casebase.knowledge.domain.supportcase.dtos.CaseResponseDto;
import dev.casebase.knowledge.domain.supportcase.dtos.CaseSummaryDto;
import dev.casebase.knowledge.domain.supportcase.enums.Stack;
import dev.casebase.knowledge.domain.supportcase.service.SupportCaseService;
import dev.casebase.knowledge.domain.tableschema.dtos.TableSchemaResponseDto;
import dev.casebase.knowledge.domain.tableschema.enums.DatabaseKind;
import dev.casebase.knowledge.domain.tableschema.service.TableSchemaService;
import dev.casebase.commons.exception.BusinessRuleException;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpTool.McpAnnotations;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

/** Tool descriptions are the prompt the assistant reads to decide when to call each one. */
@Component
public class KnowledgeMcpTools {

    private static final int DEFAULT_LIMIT = 5;
    private static final int MAX_LIMIT = 20;
    private static final int CODE_LINES = 400;
    private static final Pattern UUID_FORMAT = Pattern.compile("[0-9a-fA-F]{8}(?:-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}");

    private final CaseSearchService search;
    private final CodeSearchService code;
    private final CodeFileService files;
    private final DocumentSearchService documentSearch;
    private final DocumentService documents;
    private final SupportCaseService cases;
    private final ModuleContextService modules;
    private final TableSchemaService schemas;
    private final SavedQueryService queries;

    public KnowledgeMcpTools(CaseSearchService search, CodeSearchService code, CodeFileService files,
            DocumentSearchService documentSearch, DocumentService documents, SupportCaseService cases,
            ModuleContextService modules, TableSchemaService schemas, SavedQueryService queries) {
        this.search = search;
        this.code = code;
        this.files = files;
        this.documentSearch = documentSearch;
        this.documents = documents;
        this.cases = cases;
        this.modules = modules;
        this.schemas = schemas;
        this.queries = queries;
    }

    @McpTool(name = "search_similar_cases", description = """
        Search support tickets that were already solved. Call this FIRST for any bug, error message or support \
        ticket, before reading code. Returns the most similar cases with a score, a summary and the files changed. \
        Then call get_case with the id of the promising ones.""",
        annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, openWorldHint = false))
    public List<CaseSearchResultDto> searchSimilarCases(
            @McpToolParam(description = "The symptom in natural language, with the exact error message, class or table "
                + "names when known. Portuguese or English.") String query,
            @McpToolParam(description = "Only cases of this stack: java, angular, php, oracle, sqlserver or postgres. "
                + "Leave out when unsure.", required = false) String stack,
            @McpToolParam(description = "Maximum results, 1 to 20. Default 5.", required = false) Integer limit) {
        return search.search(required(query, "query"), Stack.from(stack), SearchMode.HYBRID, limit(limit));
    }

    @McpTool(name = "get_case", description = """
        Read one solved case in full: symptom, root cause, solution, changed files, SQL queries and lessons. \
        Use the id returned by search_similar_cases or get_module_context, or the number of a ticket to see if it is \
        already known.""",
        annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, openWorldHint = false))
    public CaseResponseDto getCase(@McpToolParam(description = "Case id (UUID) or number of the ticket") String id) {
        String value = required(id, "id").strip();
        return new CaseResponseDto(UUID_FORMAT.matcher(value).matches() ? cases.get(UUID.fromString(value))
            : cases.getByReference(value));
    }

    @McpTool(name = "search_code", description = """
        Find the source files most related to a description, in every repository the server knows. Call this when you \
        do not know which repository or file handles something. It matches paths, class and method names and doc \
        comments, not the whole source, so open the file before concluding anything: in the local clone \
        listed in ~/.config/casebase/repos.tsv when there is one, or with read_code_file.""",
        annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, openWorldHint = false))
    public List<CodeSearchResultDto> searchCode(
            @McpToolParam(description = "What the code does, or class, method and table names. Identifiers are in the "
                + "language of the code, so try English too.") String query,
            @McpToolParam(description = "Only this repository, as owner/name. Leave out to search all of them.",
                required = false) String repo,
            @McpToolParam(description = "Maximum results, 1 to 20. Default 5.", required = false) Integer limit) {
        return code.search(required(query, "query"), repo == null || repo.isBlank() ? null : repo.strip(),
            SearchMode.HYBRID, limit(limit));
    }

    @McpTool(name = "read_code_file", description = """
        Read a source file kept by the server, 400 lines at a time. Use it only when the repository is not on this \
        computer: the local copy is newer, and secrets and company names are masked in this one. Use the repo and path \
        returned by search_code.""",
        annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, openWorldHint = false))
    public CodeContentDto readCodeFile(@McpToolParam(description = "Repository, as owner/name") String repo,
            @McpToolParam(description = "Path of the file inside the repository") String path,
            @McpToolParam(description = "First line to read, from 1. Default 1.", required = false) Integer firstLine) {
        return files.read(required(repo, "repo").strip(), required(path, "path").strip(), firstLine == null ? 1 : firstLine,
            CODE_LINES);
    }

    @McpTool(name = "search_documents", description = """
        Search the documentation of the systems: how things work, business rules, runbooks, setup and the Markdown \
        files of the repositories. Call this when you need to understand something that is not a past ticket. Returns \
        the best excerpt of each document; call get_document with the id to read all of it.""",
        annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, openWorldHint = false))
    public List<DocumentSearchResultDto> searchDocuments(
            @McpToolParam(description = "What you want to know, in natural language. Portuguese or English.") String query,
            @McpToolParam(description = "Maximum results, 1 to 20. Default 5.", required = false) Integer limit) {
        return documentSearch.search(required(query, "query"), SearchMode.HYBRID, limit(limit));
    }

    @McpTool(name = "get_document", description = """
        Read one document in full, in Markdown. Use the id returned by search_documents.""",
        annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, openWorldHint = false))
    public DocumentResponseDto getDocument(@McpToolParam(description = "Document id (UUID)") String id) {
        return new DocumentResponseDto(documents.get(uuid(id, "search_documents")));
    }

    @McpTool(name = "register_document", description = """
        Save documentation so the whole team finds it: how a module works, a business rule, a runbook. Call this only \
        when the user agrees. A solved ticket goes to register_case instead. Sensitive data is redacted. The same path \
        replaces the document, so search_documents first to update the existing one instead of creating another.""",
        annotations = @McpAnnotations(idempotentHint = true, openWorldHint = false))
    public DocumentSummaryDto registerDocument(
            @McpToolParam(description = "Path that identifies it, for example billing/invoice-export.md") String path,
            @McpToolParam(description = "The whole document in Markdown, starting with a # title") String markdown) {
        return new DocumentSummaryDto(documents.register(required(path, "path"), markdown));
    }

    @McpTool(name = "get_module_context", description = """
        Explain a module of a system: what it does, its stack, source paths, recent cases and the queries that \
        solved them. Call this when the ticket names a system or module you do not know yet.""",
        annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, openWorldHint = false))
    public ModuleContextDto getModuleContext(
            @McpToolParam(description = "System name, for example billing") String system,
            @McpToolParam(description = "Module name, for example invoice-export") String module) {
        return modules.context(required(system, "system"), required(module, "module"));
    }

    @McpTool(name = "get_table_schema", description = """
        Get the columns, types and descriptions of a database table. Call this before writing or reviewing SQL, \
        instead of guessing column names.""",
        annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, openWorldHint = false))
    public List<TableSchemaResponseDto> getTableSchema(
            @McpToolParam(description = "Database kind (ORACLE, SQLSERVER, POSTGRES) or schema owner, for example HR")
            String database, @McpToolParam(description = "Table name, without the owner") String table) {
        return schemas.find(required(database, "database"), required(table, "table")).stream()
            .map(TableSchemaResponseDto::new).toList();
    }

    @McpTool(name = "search_saved_queries", description = """
        Search SQL queries saved for investigation and data fixes. Call this before writing a diagnostic query \
        from scratch. Results are text to review: this tool never runs them.""",
        annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, openWorldHint = false))
    public List<SavedQueryResponseDto> searchSavedQueries(
            @McpToolParam(description = "What the query should do, in natural language") String query,
            @McpToolParam(description = "ORACLE, SQLSERVER or POSTGRES", required = false) DatabaseKind dialect) {
        return queries.search(required(query, "query"), dialect, DEFAULT_LIMIT).stream()
            .map(SavedQueryResponseDto::new).toList();
    }

    @McpTool(name = "register_case", description = """
        Save a ticket so it can be found next time. Call this only when the user agrees or asked for tickets to be \
        saved automatically. Say it in the text when the cause was not confirmed or nothing was changed. Sensitive data \
        is redacted before saving. Sending the same id again replaces the case. The Markdown is either the full ticket \
        report of the /chamado skill ('# Chamado <number> — <title>', a table of fields and the numbered sections), or \
        a short case: a YAML front matter (id, system, module, stack, tags, resolved_at), one '# Title' and the sections \
        '## Symptom', '## Root cause', '## Solution', '## Changed files', '## Queries' and '## Lessons', in English \
        or Portuguese. Title, Symptom and Solution are required.""",
        annotations = @McpAnnotations(destructiveHint = false, idempotentHint = true, openWorldHint = false))
    public CaseSummaryDto registerCase(@McpToolParam(description = "The whole case in Markdown") String markdown) {
        return new CaseSummaryDto(cases.importMarkdown(markdown));
    }

    private static UUID uuid(String id, String tool) {
        try {
            return UUID.fromString(required(id, "id").strip());
        } catch (IllegalArgumentException e) {
            throw new BusinessRuleException("id must be a UUID returned by " + tool + ".");
        }
    }

    private static int limit(Integer limit) {
        return limit == null ? DEFAULT_LIMIT : Math.clamp(limit, 1, MAX_LIMIT);
    }

    private static String required(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new BusinessRuleException(name + " is required.");
        }
        return value;
    }
}
