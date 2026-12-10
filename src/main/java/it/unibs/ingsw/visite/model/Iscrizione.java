package it.unibs.ingsw.visite.model;

import java.util.Objects;

/** Iscrizione di un fruitore (per sé e per eventuali accompagnatori) a una visita. */
public final class Iscrizione extends Entita {

    private final String codice;
    private final Visita visita;
    private final Fruitore fruitore;
    private final int numeroPersone;

    public Iscrizione(long id, String codice, Visita visita, Fruitore fruitore, int numeroPersone) {
        super(id);
        this.codice = Objects.requireNonNull(codice, "codice");
        this.visita = Objects.requireNonNull(visita, "visita");
        this.fruitore = Objects.requireNonNull(fruitore, "fruitore");
        if (numeroPersone < 1) {
            throw new IllegalArgumentException("numeroPersone < 1");
        }
        this.numeroPersone = numeroPersone;
    }

    /** Codice univoco da presentare al volontario il giorno della visita. */
    public String codice() {
        return codice;
    }

    public Visita visita() {
        return visita;
    }

    public Fruitore fruitore() {
        return fruitore;
    }

    public int numeroPersone() {
        return numeroPersone;
    }

    @Override
    public String toString() {
        return codice;
    }
}
