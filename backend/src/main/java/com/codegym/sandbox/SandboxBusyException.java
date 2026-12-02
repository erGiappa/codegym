package com.codegym.sandbox;

public class SandboxBusyException extends RuntimeException {
    public SandboxBusyException() {
        super("Il sistema di esecuzione è occupato. Riprova tra qualche secondo.");
    }
}
