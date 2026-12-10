package it.unibs.ingsw.visite.model;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/**
 * Caratteristiche di un tipo di visita (value object immutabile e già validato).
 *
 * @param giorni giorni della settimana in cui la visita può svolgersi
 * @param durataMinuti la visita deve concludersi entro le 23:59 dello stesso giorno
 */
public record DatiTipoVisita(String titolo,
                             String descrizione,
                             String puntoIncontro,
                             Periodo periodo,
                             Set<DayOfWeek> giorni,
                             LocalTime oraInizio,
                             int durataMinuti,
                             boolean bigliettoNecessario,
                             int minPartecipanti,
                             int maxPartecipanti) {

    public static final int MAX_PARTECIPANTI = 500;
    private static final int ULTIMO_MINUTO_DEL_GIORNO = 23 * 60 + 59;

    public DatiTipoVisita {
        titolo = Validazione.testo(titolo, "campo.titolo", Validazione.MAX_NOME);
        descrizione = Validazione.testo(descrizione, "campo.descrizione", Validazione.MAX_DESCRIZIONE);
        puntoIncontro = Validazione.testo(puntoIncontro, "campo.punto_incontro", Validazione.MAX_TESTO);
        Objects.requireNonNull(periodo, "periodo");
        Objects.requireNonNull(oraInizio, "oraInizio");
        if (giorni == null || giorni.isEmpty()) {
            throw new EccezioneDominio("err.tipo.giorni_vuoti");
        }
        giorni = Collections.unmodifiableSet(EnumSet.copyOf(giorni));
        oraInizio = oraInizio.truncatedTo(ChronoUnit.MINUTES);
        if (durataMinuti <= 0) {
            throw new EccezioneDominio("err.tipo.durata_non_valida");
        }
        if (oraInizio.getHour() * 60 + oraInizio.getMinute() + durataMinuti > ULTIMO_MINUTO_DEL_GIORNO) {
            throw new EccezioneDominio("err.tipo.oltre_mezzanotte", oraInizio, durataMinuti);
        }
        if (minPartecipanti < 1) {
            throw new EccezioneDominio("err.tipo.min_non_valido");
        }
        if (maxPartecipanti < minPartecipanti) {
            throw new EccezioneDominio("err.tipo.max_minore_min", minPartecipanti, maxPartecipanti);
        }
        if (maxPartecipanti > MAX_PARTECIPANTI) {
            throw new EccezioneDominio("err.tipo.max_eccessivo", MAX_PARTECIPANTI);
        }
    }

    public LocalTime oraFine() {
        return oraInizio.plusMinutes(durataMinuti);
    }

    /** Intervalli orari semiaperti [inizio, fine): una visita può iniziare quando l'altra finisce. */
    public boolean orarioSiSovrapponeA(DatiTipoVisita altro) {
        return oraInizio.isBefore(altro.oraFine()) && altro.oraInizio.isBefore(oraFine());
    }

    /**
     * Vero se, in almeno un anno, le due visite potrebbero svolgersi nello stesso giorno
     * in orari sovrapposti: periodi che si intersecano, almeno un giorno della settimana in comune
     * e orari sovrapposti.
     */
    public boolean potenzialmenteSovrappostaA(DatiTipoVisita altro) {
        return orarioSiSovrapponeA(altro)
                && !Collections.disjoint(giorni, altro.giorni)
                && periodo.siInterseca(altro.periodo);
    }
}
