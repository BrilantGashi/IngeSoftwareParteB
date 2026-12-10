package it.unibs.ingsw.visite.model;

import java.util.Objects;

/** Riferimento a un testo localizzato usato come argomento di un messaggio (es. il nome di un campo). */
public record Etichetta(String chiave) implements Localizzabile {

    public Etichetta {
        Objects.requireNonNull(chiave, "chiave");
    }
}
