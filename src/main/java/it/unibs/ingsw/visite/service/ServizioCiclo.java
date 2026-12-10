package it.unibs.ingsw.visite.service;

import it.unibs.ingsw.visite.model.CicloMensile;
import it.unibs.ingsw.visite.model.EccezioneDominio;
import it.unibs.ingsw.visite.model.FaseCiclo;
import it.unibs.ingsw.visite.model.GeneratorePiano;
import it.unibs.ingsw.visite.model.ParametriSistema;
import it.unibs.ingsw.visite.model.Sistema;
import it.unibs.ingsw.visite.model.StatoVisita;
import it.unibs.ingsw.visite.model.Visita;
import it.unibs.ingsw.visite.persistence.Persistenza;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;

/**
 * Casi d'uso del ciclo mensile: avanzamento delle fasi, generazione del piano, chiusura delle iscrizioni,
 * date precluse, parametri e aggiornamento automatico degli stati delle visite al passare dei giorni.
 */
public final class ServizioCiclo {

    /** Esito della chiusura delle iscrizioni. */
    public record EsitoChiusura(int confermate, int cancellate) {
    }

    private final Sistema sistema;
    private final Persistenza persistenza;
    private final Clock orologio;
    private final GeneratorePiano generatore = new GeneratorePiano();

    public ServizioCiclo(Sistema sistema, Persistenza persistenza, Clock orologio) {
        this.sistema = sistema;
        this.persistenza = persistenza;
        this.orologio = orologio;
    }

    public LocalDate oggi() {
        return LocalDate.now(orologio);
    }

    public CicloMensile ciclo() {
        return sistema.ciclo();
    }

    /** RACCOLTA_DISPONIBILITA → GENERAZIONE_PIANO: le disponibilità vengono congelate e il mese avanza. */
    public void chiudiRaccoltaDisponibilita() {
        CicloMensile ciclo = sistema.ciclo();
        ciclo.richiediFase(FaseCiclo.RACCOLTA_DISPONIBILITA);
        salvaCiclo(ciclo.avanza());
    }

    /** GENERAZIONE_PIANO → MODIFICA_CORPO_DATI: crea le visite del mese del piano. */
    public List<Visita> generaPiano() {
        CicloMensile ciclo = sistema.ciclo();
        ciclo.richiediFase(FaseCiclo.GENERAZIONE_PIANO);
        List<Visita> nuove = generatore.genera(sistema, ciclo.mesePiano(), oggi());
        CicloMensile prossimo = ciclo.avanza();
        persistenza.database().inTransazione(c -> {
            for (Visita v : nuove) {
                persistenza.visite().inserisci(c, v);
            }
            persistenza.parametri().salvaCiclo(c, prossimo);
        });
        sistema.archivio().aggiungiTutte(nuove);
        sistema.impostaCiclo(prossimo);
        return nuove;
    }

    /** MODIFICA_CORPO_DATI → RACCOLTA_ISCRIZIONI: i fruitori possono iscriversi alle visite del piano. */
    public void apriRaccoltaIscrizioni() {
        CicloMensile ciclo = sistema.ciclo();
        ciclo.richiediFase(FaseCiclo.MODIFICA_CORPO_DATI);
        salvaCiclo(ciclo.avanza());
    }

    /**
     * RACCOLTA_ISCRIZIONI → RACCOLTA_DISPONIBILITA: ogni visita del piano ancora aperta viene confermata
     * se ha raggiunto il numero minimo di iscritti, altrimenti cancellata.
     */
    public EsitoChiusura chiudiRaccoltaIscrizioni() {
        CicloMensile ciclo = sistema.ciclo();
        ciclo.richiediFase(FaseCiclo.RACCOLTA_ISCRIZIONI);
        Map<Visita, StatoVisita> cambi = new LinkedHashMap<>();
        for (Visita v : sistema.archivio().nelMese(ciclo.mesePiano())) {
            if (v.stato().aperta()) {
                cambi.put(v, v.statoAllaChiusura());
            }
        }
        CicloMensile prossimo = ciclo.avanza();
        persistenza.database().inTransazione(c -> {
            for (Map.Entry<Visita, StatoVisita> e : cambi.entrySet()) {
                persistenza.visite().aggiornaStato(c, e.getKey(), e.getValue());
            }
            persistenza.parametri().salvaCiclo(c, prossimo);
        });
        cambi.forEach(Visita::cambiaStato);
        sistema.impostaCiclo(prossimo);
        int confermate = (int) cambi.values().stream().filter(s -> s == StatoVisita.CONFERMATA).count();
        return new EsitoChiusura(confermate, cambi.size() - confermate);
    }

    /**
     * Allinea gli stati delle visite alla data odierna (iscrizioni chiuse il giorno della visita,
     * visite confermate e passate archiviate come effettuate).
     *
     * @return quante visite hanno cambiato stato
     */
    public int aggiornaStatiAutomatici() {
        if (!sistema.configurato()) {
            return 0;
        }
        LocalDate oggi = oggi();
        Map<Visita, StatoVisita> cambi = new LinkedHashMap<>();
        for (Visita v : sistema.archivio().tutte()) {
            StatoVisita nuovo = v.statoAl(oggi);
            if (nuovo != v.stato()) {
                cambi.put(v, nuovo);
            }
        }
        if (!cambi.isEmpty()) {
            persistenza.database().inTransazione(c -> {
                for (Map.Entry<Visita, StatoVisita> e : cambi.entrySet()) {
                    persistenza.visite().aggiornaStato(c, e.getKey(), e.getValue());
                }
            });
            cambi.forEach(Visita::cambiaStato);
        }
        return cambi.size();
    }

    /**
     * Se il sistema è rimasto inutilizzato a lungo, la raccolta delle disponibilità aperta può riguardare
     * un mese già iniziato: in tal caso il ciclo viene riallineato al calendario, come se ripartisse oggi.
     * Un semplice ritardo di qualche giorno non fa saltare nessun mese.
     *
     * @return vero se il ciclo è stato riallineato
     */
    public boolean riallineaCiclo() {
        if (!sistema.configurato()) {
            return false;
        }
        CicloMensile ciclo = sistema.ciclo();
        boolean inRitardo = ciclo.fase() == FaseCiclo.RACCOLTA_DISPONIBILITA
                && !ciclo.meseDisponibilita().isAfter(YearMonth.from(oggi()));
        if (!inRitardo) {
            return false;
        }
        salvaCiclo(CicloMensile.iniziale(oggi()));
        return true;
    }

    // ------------------------------------------------------------------ date precluse e parametri

    /** Le date precluse si indicano per il mese i+3, in qualunque fase del ciclo. */
    public YearMonth meseDatePrecluse() {
        return sistema.ciclo().meseDatePrecluse();
    }

    public SortedSet<LocalDate> datePrecluse() {
        return sistema.calendario().precluseNelMese(meseDatePrecluse());
    }

    /** Sostituisce le date precluse del mese i+3 con quelle indicate. */
    public void impostaDatePrecluse(Set<LocalDate> selezione) {
        YearMonth mese = meseDatePrecluse();
        for (LocalDate data : selezione) {
            if (!YearMonth.from(data).equals(mese)) {
                throw new EccezioneDominio("err.date_precluse.fuori_mese", data, mese);
            }
        }
        Set<LocalDate> attuali = new TreeSet<>(datePrecluse());
        Set<LocalDate> aggiunte = new TreeSet<>(selezione);
        aggiunte.removeAll(attuali);
        Set<LocalDate> rimosse = new TreeSet<>(attuali);
        rimosse.removeAll(selezione);
        if (aggiunte.isEmpty() && rimosse.isEmpty()) {
            return;
        }
        persistenza.database().inTransazione(c -> {
            for (LocalDate d : aggiunte) {
                persistenza.calendario().inserisci(c, d);
            }
            for (LocalDate d : rimosse) {
                persistenza.calendario().elimina(c, d);
            }
        });
        aggiunte.forEach(sistema.calendario()::aggiungi);
        rimosse.forEach(sistema.calendario()::rimuovi);
    }

    public void impostaMaxPersone(int max) {
        ParametriSistema nuovi = new ParametriSistema(max);
        persistenza.database().inTransazione(c -> persistenza.parametri().salvaParametri(c, nuovi));
        sistema.impostaParametri(nuovi);
    }

    private void salvaCiclo(CicloMensile nuovo) {
        persistenza.database().inTransazione(c -> persistenza.parametri().salvaCiclo(c, nuovo));
        sistema.impostaCiclo(nuovo);
    }
}
