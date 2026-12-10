package it.unibs.ingsw.visite.model;

import java.time.LocalDate;
import java.time.MonthDay;
import java.util.Objects;

/**
 * Periodo dell'anno (senza anno) in cui un tipo di visita è programmabile, estremi inclusi.
 * Può scavalcare la fine dell'anno: 01/11 - 28/02 comprende novembre, dicembre, gennaio e febbraio.
 */
public record Periodo(MonthDay inizio, MonthDay fine) {

    public static final Periodo TUTTO_L_ANNO = new Periodo(MonthDay.of(1, 1), MonthDay.of(12, 31));

    /** Anno bisestile di riferimento per scorrere tutti i giorni possibili (29 febbraio compreso). */
    private static final int ANNO_BISESTILE = 2024;

    public Periodo {
        Objects.requireNonNull(inizio, "inizio");
        Objects.requireNonNull(fine, "fine");
    }

    public boolean scavallaAnno() {
        return inizio.isAfter(fine);
    }

    public boolean contiene(MonthDay giorno) {
        if (!scavallaAnno()) {
            return !giorno.isBefore(inizio) && !giorno.isAfter(fine);
        }
        return !giorno.isBefore(inizio) || !giorno.isAfter(fine);
    }

    public boolean contiene(LocalDate data) {
        return contiene(MonthDay.from(data));
    }

    /** Vero se esiste almeno un giorno dell'anno compreso in entrambi i periodi. */
    public boolean siInterseca(Periodo altro) {
        LocalDate giorno = LocalDate.of(ANNO_BISESTILE, 1, 1);
        while (giorno.getYear() == ANNO_BISESTILE) {
            if (contiene(giorno) && altro.contiene(giorno)) {
                return true;
            }
            giorno = giorno.plusDays(1);
        }
        return false;
    }
}
