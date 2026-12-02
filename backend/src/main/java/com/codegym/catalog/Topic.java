package com.codegym.catalog;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "topic")
public class Topic extends CatalogEntity {

    private Long moduleId;
    private String description = "";

    public Long getModuleId() { return moduleId; }
    public void setModuleId(Long moduleId) { this.moduleId = moduleId; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
