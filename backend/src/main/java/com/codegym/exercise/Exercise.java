package com.codegym.exercise;

import java.util.ArrayList;
import java.util.List;

import com.codegym.catalog.CatalogEntity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

@Entity
@Table(name = "exercise")
public class Exercise extends CatalogEntity {

    private Long topicId;

    /** Consegna in Markdown. */
    @Column(nullable = false)
    private String statement = "";

    @Column(nullable = false)
    private String starterCode = "";

    /** Caricati insieme all'esercizio: al massimo 20 per esercizio. */
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "exercise_id", nullable = false)
    @OrderBy("sortOrder ASC")
    private List<TestCase> tests = new ArrayList<>();

    public Long getTopicId() { return topicId; }
    public void setTopicId(Long topicId) { this.topicId = topicId; }
    public String getStatement() { return statement; }
    public void setStatement(String statement) { this.statement = statement; }
    public String getStarterCode() { return starterCode; }
    public void setStarterCode(String starterCode) { this.starterCode = starterCode; }
    public List<TestCase> getTests() { return tests; }
}
