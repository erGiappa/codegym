package com.codegym.catalog;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "subject")
public class Subject extends CatalogEntity {

    private String description = "";

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
