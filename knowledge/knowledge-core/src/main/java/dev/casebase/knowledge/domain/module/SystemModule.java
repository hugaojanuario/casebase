package dev.casebase.knowledge.domain.module;

import java.util.List;

import dev.casebase.knowledge.domain.supportcase.enums.Stack;
import dev.casebase.knowledge.domain.system.SupportSystem;
import dev.casebase.knowledge.infra.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "modules")
public class SystemModule extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "system_id", nullable = false, updatable = false)
    private SupportSystem system;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "description", columnDefinition = "text")
    private String description;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "stack", nullable = false, columnDefinition = "text[]")
    private List<String> stack = List.of();

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "paths", nullable = false, columnDefinition = "text[]")
    private List<String> paths = List.of();

    protected SystemModule() {
    }

    public SystemModule(SupportSystem system, String name) {
        this.system = system;
        this.name = name.strip();
    }

    public void describe(String description, List<Stack> stack, List<String> paths) {
        this.description = description;
        this.stack = Stack.names(stack);
        this.paths = List.copyOf(paths);
    }

    public SupportSystem getSystem() {
        return system;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public List<Stack> getStack() {
        return Stack.parse(stack);
    }

    public List<String> getPaths() {
        return paths;
    }
}
