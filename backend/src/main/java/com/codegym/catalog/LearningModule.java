package com.codegym.catalog;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** Modulo di una materia (non si chiama `Module` per non confondersi con java.lang.Module). */
@Entity
@Table(name = "module")
public class LearningModule extends CatalogEntity {

    private Long subjectId;
    private String description = "";

    public Long getSubjectId() { return subjectId; }
    public void setSubjectId(Long subjectId) { this.subjectId = subjectId; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
