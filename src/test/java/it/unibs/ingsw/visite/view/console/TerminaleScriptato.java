package it.unibs.ingsw.visite.view.console;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/**
 * Terminale per i test: legge le risposte da un copione e registra tutto ciò che viene scritto,
 * risposte comprese (come le vedrebbe l'utente; le password sono mascherate).
 */
public final class TerminaleScriptato implements Terminale {

    private final Deque<String> copione;
    private final StringBuilder uscita = new StringBuilder();
    private boolean finito;

    public TerminaleScriptato(List<String> risposte) {
        this.copione = new ArrayDeque<>(risposte);
    }

    public TerminaleScriptato(String... risposte) {
        this(List.of(risposte));
    }

    @Override
    public String leggiRiga() {
        String riga = prossima();
        uscita.append(riga).append('\n');
        return riga;
    }

    @Override
    public String leggiPassword() {
        String riga = prossima();
        uscita.append("*".repeat(riga.length())).append('\n');
        return riga;
    }

    private String prossima() {
        if (copione.isEmpty()) {
            finito = true;
            throw new FineInputException();
        }
        return copione.poll();
    }

    @Override
    public void scrivi(String testo) {
        uscita.append(testo);
    }

    @Override
    public void scriviRiga(String testo) {
        uscita.append(testo).append('\n');
    }

    public String uscita() {
        return uscita.toString();
    }

    /** Vero se il programma ha chiesto più risposte di quante ne contenesse il copione. */
    public boolean copioneEsaurito() {
        return finito;
    }

    public int risposteRimaste() {
        return copione.size();
    }
}
