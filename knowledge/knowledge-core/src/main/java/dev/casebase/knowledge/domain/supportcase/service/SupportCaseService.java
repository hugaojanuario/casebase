package dev.casebase.knowledge.domain.supportcase.service;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import dev.casebase.commons.security.CallerContext;
import dev.casebase.events.CaseRegistered;
import dev.casebase.knowledge.domain.chunk.enums.SourceType;
import dev.casebase.knowledge.domain.chunk.repository.ChunkRepository;
import dev.casebase.knowledge.domain.module.SystemModule;
import dev.casebase.knowledge.domain.module.service.SystemModuleService;
import dev.casebase.knowledge.domain.supportcase.SupportCase;
import dev.casebase.knowledge.domain.supportcase.dtos.CaseQueryDto;
import dev.casebase.knowledge.domain.supportcase.dtos.CaseRequestDto;
import dev.casebase.knowledge.domain.supportcase.enums.CaseSource;
import dev.casebase.knowledge.domain.supportcase.repository.SupportCaseRepository;
import dev.casebase.commons.exception.BusinessRuleException;
import dev.casebase.commons.exception.NotFoundException;
import dev.casebase.knowledge.infra.messaging.OutboxRepository;
import dev.casebase.commons.redaction.Redactor;
import dev.casebase.knowledge.infra.storage.StorageService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SupportCaseService {

    private final SupportCaseRepository cases;
    private final SystemModuleService modules;
    private final CaseMarkdownParser parser;
    private final TicketReportParser reports;
    private final FreeFormCaseParser freeForm;
    private final ChunkRepository chunks;
    private final Redactor redactor;
    private final StorageService storage;
    private final Validator validator;
    private final OutboxRepository outbox;

    public SupportCaseService(SupportCaseRepository cases, SystemModuleService modules, CaseMarkdownParser parser,
            TicketReportParser reports, FreeFormCaseParser freeForm, ChunkRepository chunks, Redactor redactor,
            StorageService storage, Validator validator, OutboxRepository outbox) {
        this.cases = cases;
        this.modules = modules;
        this.parser = parser;
        this.reports = reports;
        this.freeForm = freeForm;
        this.chunks = chunks;
        this.redactor = redactor;
        this.storage = storage;
        this.validator = validator;
        this.outbox = outbox;
    }

    @Transactional(readOnly = true)
    public Page<SupportCase> list(UUID moduleId, Pageable pageable) {
        return cases.list(moduleId, pageable);
    }

    @Transactional(readOnly = true)
    public SupportCase get(UUID id) {
        return cases.findById(id).orElseThrow(() -> new NotFoundException("Case", id));
    }

    /** By the number of the ticket, for when it comes back. */
    @Transactional(readOnly = true)
    public SupportCase getByReference(String ticket) {
        String reference = TicketReportParser.reference(ticket);
        return cases.findByExternalRef(reference).orElseThrow(() -> new NotFoundException("Case", reference));
    }

    @Transactional(readOnly = true)
    public List<SupportCase> recent(UUID moduleId, int limit) {
        return cases.findByModuleIdOrderByResolvedAtDescCreatedAtDesc(moduleId, Limit.of(limit));
    }

    @Transactional
    public SupportCase importMarkdown(String markdown) {
        if (markdown == null || markdown.isBlank()) {
            throw new BusinessRuleException("Case is empty.");
        }
        CaseRequestDto report = reports.parse(markdown);
        return store(report == null ? parser.parse(markdown) : report, markdown);
    }

    /** For notes that already existed: the case format is preferred, but any Markdown is accepted. */
    @Transactional
    public SupportCase importNotes(String markdown, String name) {
        if (markdown == null || markdown.isBlank()) {
            throw new BusinessRuleException("Case is empty.");
        }
        CaseRequestDto dto = reports.parse(markdown);
        if (dto == null) {
            try {
                dto = parser.parse(markdown);
            } catch (BusinessRuleException e) {
                dto = freeForm.parse(markdown, name);
            }
        }
        return store(dto.externalRef() == null ? dto.withReference(FreeFormCaseParser.reference(name)) : dto, markdown);
    }

    @Transactional
    public void delete(UUID id) {
        SupportCase c = get(id);
        chunks.delete(SourceType.CASE, List.of(id));
        cases.delete(c);
        if (c.getStorageKey() != null) {
            storage.delete(c.getStorageKey());
        }
    }

    private SupportCase store(CaseRequestDto dto, String markdown) {
        SupportCase c = register(dto, CaseSource.MARKDOWN);
        c.storedAt("cases/" + c.getId() + ".md");
        storage.save(c.getStorageKey(), redactor.redact(markdown).getBytes(StandardCharsets.UTF_8), "text/markdown");
        return c;
    }

    /** Registering an external_ref again updates the existing case. */
    @Transactional
    public SupportCase register(CaseRequestDto dto, CaseSource source) {
        validate(dto);
        SupportCase c = dto.externalRef() == null ? new SupportCase(null, source)
            : cases.findByExternalRef(dto.externalRef()).orElseGet(() -> new SupportCase(dto.externalRef(), source));
        c.describe(redactor.redact(dto.title()), redactor.redact(dto.symptom()), redactor.redact(dto.rootCause()),
            redactor.redact(dto.solution()), redactor.redact(dto.lessons()));
        c.classify(module(dto), dto.stack(), redactor.redact(dto.tags()), redactor.redact(dto.filesChanged()),
            dto.resolvedAt());
        c.registeredBy(CallerContext.name());
        c.clearQueries();
        for (CaseQueryDto q : dto.queries() == null ? List.<CaseQueryDto>of() : dto.queries()) {
            c.addQuery(q.dialect(), redactor.redact(q.sql()), redactor.redact(q.description()));
        }
        SupportCase saved = cases.saveAndFlush(c);
        outbox.append("case", new CaseRegistered(saved.getId()));
        return saved;
    }

    private SystemModule module(CaseRequestDto dto) {
        if (dto.system() == null || dto.system().isBlank()) {
            return null;
        }
        return modules.findOrCreate(dto.system(), dto.module() == null || dto.module().isBlank() ? "general" : dto.module());
    }

    private void validate(CaseRequestDto dto) {
        Set<ConstraintViolation<CaseRequestDto>> violations = validator.validate(dto);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
    }
}
