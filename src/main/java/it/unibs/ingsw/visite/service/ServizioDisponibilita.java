package it.unibs.ingsw.visite.service;

import it.unibs.ingsw.visite.model.EccezioneDominio;
import it.unibs.ingsw.visite.model.FaseCiclo;
import it.unibs.ingsw.visite.model.Sistema;
import it.unibs.ingsw.visite.model.TipoVisita;
import it.unibs.ingsw.visite.model.Volontario;
import it.unibs.ingsw.visite.persistence.Persistenza;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;

/** Casi d'uso del volontario sulle proprie disponibilità (mese i+2). */
public final class ServizioDisponibilita {

    private final Sistema sistema;
    private final Persistenza persistenza;

    public ServizioDisponibilita(Sistema sistema, Persistenza persistenza) {
        this.sistema = sistema;
        this.persistenza = persistenza;
    }

    public YearMonth mese() {
        return sistema.ciclo().meseDisponibilita();
    }

    public boolean raccoltaAperta() {
        return sistema.ciclo().fase() == FaseCiclo.RACCOLTA_DISPONIBILITA;
    }

    /**
     * Giorni del mese in cui il volontario può dichiararsi disponibile: non preclusi e in cui almeno
     * uno dei suoi tipi di visita è programmabile (periodo e giorno della settimana).
     */
    public SortedSet<LocalDate> giorniSelezionabili(Volontario volontario) {
        YearMonth mese = mese();
        List<TipoVisita> tipi = sistema.corpoDati().tipiAttiviDi(volontario);
        SortedSet<LocalDate> giorni = new TreeSet<>();
        for (LocalDate d = mese.atDay(1); !d.isAfter(mese.atEndOfMonth()); d = d.plusDays(1)) {
            final LocalDate giorno = d;
            if (!sistema.calendario().preclusa(giorno) && tipi.stream().anyMatch(t -> t.programmabileIl(giorno))) {
                giorni.add(giorno);
            }
        }
        return giorni;
    }

    /** Disponibilità attuali del volontario nel mese, limitate ai giorni ancora selezionabili. */
    public SortedSet<LocalDate> disponibilita(Volontario volontario) {
        SortedSet<LocalDate> attuali = new TreeSet<>(volontario.disponibilitaNelMese(mese()));
        attuali.retainAll(giorniSelezionabili(volontario));
        return attuali;
    }

    /** Sostituisce le disponibilità del volontario per il mese i+2 con la selezione indicata. */
    public void impostaDisponibilita(Volontario volontario, Set<LocalDate> selezione) {
        sistema.ciclo().richiediFase(FaseCiclo.RACCOLTA_DISPONIBILITA);
        Set<LocalDate> ammessi = giorniSelezionabili(volontario);
        for (LocalDate d : selezione) {
            if (!ammessi.contains(d)) {
                throw new EccezioneDominio("err.disponibilita.giorno_non_ammesso", d);
            }
        }
        Set<LocalDate> attuali = new TreeSet<>(volontario.disponibilitaNelMese(mese()));
        Set<LocalDate> aggiunte = new TreeSet<>(selezione);
        aggiunte.removeAll(attuali);
        Set<LocalDate> rimosse = new TreeSet<>(attuali);
        rimosse.removeAll(selezione);
        if (aggiunte.isEmpty() && rimosse.isEmpty()) {
            return;
        }
        persistenza.database().inTransazione(c -> {
            for (LocalDate d : aggiunte) {
                persistenza.disponibilita().inserisci(c, volontario, d);
            }
            for (LocalDate d : rimosse) {
                persistenza.disponibilita().elimina(c, volontario, d);
            }
        });
        aggiunte.forEach(volontario::aggiungiDisponibilita);
        rimosse.forEach(volontario::rimuoviDisponibilita);
    }
}
