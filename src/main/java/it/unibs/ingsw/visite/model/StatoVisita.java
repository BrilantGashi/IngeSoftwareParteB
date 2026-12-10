package it.unibs.ingsw.visite.model;

import java.util.Locale;

/**
 * Stati del ciclo di vita di una visita.
 * <pre>
 *   PROPOSTA ⇄ COMPLETA ──(chiusura iscrizioni)──▶ CONFERMATA ──(data passata)──▶ EFFETTUATA
 *        └────────────────────────────────────────▶ CANCELLATA
 * </pre>
 */
public enum StatoVisita implements Localizzabile {
    PROPOSTA,
    COMPLETA,
    CONFERMATA,
    CANCELLATA,
    EFFETTUATA;

    @Override
    public String chiave() {
        return "enum.stato." + name().toLowerCase(Locale.ROOT);
    }

    /** Vero finché la visita raccoglie iscrizioni (e disdette). */
    public boolean aperta() {
        return this == PROPOSTA || this == COMPLETA;
    }

    /** Transizioni ammesse, anche in più passi (es. PROPOSTA → EFFETTUATA se nessuno ha chiuso le iscrizioni). */
    public boolean puoEvolvereIn(StatoVisita nuovo) {
        return switch (this) {
            case PROPOSTA -> nuovo == COMPLETA || nuovo == CONFERMATA || nuovo == CANCELLATA || nuovo == EFFETTUATA;
            case COMPLETA -> nuovo == PROPOSTA || nuovo == CONFERMATA || nuovo == CANCELLATA || nuovo == EFFETTUATA;
            case CONFERMATA -> nuovo == EFFETTUATA;
            case CANCELLATA, EFFETTUATA -> false;
        };
    }
}
