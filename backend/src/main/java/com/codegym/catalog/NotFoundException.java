package com.codegym.catalog;

public class NotFoundException extends RuntimeException {
    public NotFoundException(String what, Long id) {
        super(what + " non trovato/a (id " + id + ")");
    }
}
