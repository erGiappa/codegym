package com.codegym.exercise;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Caso di test di un esercizio: input da tastiera (stdin) e output atteso. */
@Entity
@Table(name = "test_case")
public class TestCase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(nullable = false)
    private String stdin = "";

    @Column(name = "expected_output", nullable = false)
    private String expectedOutput = "";

    protected TestCase() {
    }

    public TestCase(int sortOrder, String stdin, String expectedOutput) {
        this.sortOrder = sortOrder;
        this.stdin = stdin;
        this.expectedOutput = expectedOutput;
    }

    public Long getId() { return id; }
    public int getSortOrder() { return sortOrder; }
    public String getStdin() { return stdin; }
    public String getExpectedOutput() { return expectedOutput; }
}
