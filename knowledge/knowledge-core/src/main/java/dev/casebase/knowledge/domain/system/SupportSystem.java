package dev.casebase.knowledge.domain.system;

import dev.casebase.knowledge.infra.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "systems")
public class SupportSystem extends BaseEntity {

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "description", columnDefinition = "text")
    private String description;

    protected SupportSystem() {
    }

    public SupportSystem(String name, String description) {
        this.name = name.strip();
        this.description = description;
    }

    public void describe(String description) {
        this.description = description;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }
}
