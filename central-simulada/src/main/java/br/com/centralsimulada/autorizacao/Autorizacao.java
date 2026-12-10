package br.com.centralsimulada.autorizacao;

public sealed interface Autorizacao {

    String id();

    static Autorizacao nova(String id) {
        return new Nova(id);
    }

    static Autorizacao existente(String id) {
        return new Existente(id);
    }

    record Nova(String id) implements Autorizacao {
    }

    record Existente(String id) implements Autorizacao {
    }
}
