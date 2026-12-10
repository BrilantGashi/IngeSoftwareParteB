package it.unibs.ingsw.visite.service;

import it.unibs.ingsw.visite.model.EccezioneDominio;
import it.unibs.ingsw.visite.model.FaseCiclo;
import it.unibs.ingsw.visite.model.Fruitore;
import it.unibs.ingsw.visite.model.Iscrizione;
import it.unibs.ingsw.visite.model.Sistema;
import it.unibs.ingsw.visite.model.StatoVisita;
import it.unibs.ingsw.visite.model.Visita;
import it.unibs.ingsw.visite.persistence.Persistenza;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.random.RandomGenerator;

/** Casi d'uso del fruitore: consultazione delle visite, iscrizione e disdetta. */
public final class ServizioIscrizioni {

    /** Alfabeto dei codici di prenotazione, senza caratteri ambigui (0/O, 1/I/L). */
    private static final String ALFABETO = "23456789ABCDEFGHJKMNPQRSTUVWXYZ";
    private static final int LUNGHEZZA_CODICE = 6;

    private final Sistema sistema;
    private final Persistenza persistenza;
    private final Clock orologio;
    private final RandomGenerator random;

    public ServizioIscrizioni(Sistema sistema, Persistenza persistenza, Clock orologio) {
        this(sistema, persistenza, orologio, new SecureRandom());
    }

    ServizioIscrizioni(Sistema sistema, Persistenza persistenza, Clock orologio, RandomGenerator random) {
        this.sistema = sistema;
        this.persistenza = persistenza;
        this.orologio = orologio;
        this.random = random;
    }

    public LocalDate oggi() {
        return LocalDate.now(orologio);
    }

    public boolean raccoltaAperta() {
        return sistema.configurato() && sistema.ciclo().fase() == FaseCiclo.RACCOLTA_ISCRIZIONI;
    }

    public YearMonth mesePiano() {
        return sistema.ciclo().mesePiano();
    }

    public int maxPersonePerIscrizione() {
        return sistema.parametri().maxPersonePerIscrizione();
    }

    /** Visite del piano a cui il fruitore può ancora iscriversi. */
    public List<Visita> visitePrenotabili(Fruitore fruitore) {
        if (!raccoltaAperta()) {
            return List.of();
        }
        LocalDate oggi = oggi();
        return sistema.archivio().nelMese(mesePiano()).stream()
                .filter(v -> v.prenotabile(oggi) && v.iscrizioneDi(fruitore).isEmpty())
                .toList();
    }

    /** Visite visibili ai fruitori: proposte, complete, confermate e cancellate non ancora passate. */
    public List<Visita> visiteInProgramma() {
        LocalDate oggi = oggi();
        return sistema.archivio().tutte().stream()
                .filter(v -> v.stato() != StatoVisita.EFFETTUATA && !v.data().isBefore(oggi))
                .toList();
    }

    public List<Iscrizione> iscrizioniDi(Fruitore fruitore) {
        return sistema.archivio().iscrizioniDi(fruitore);
    }

    /** Iscrizioni che il fruitore può ancora disdire. */
    public List<Iscrizione> iscrizioniDisdicibili(Fruitore fruitore) {
        LocalDate oggi = oggi();
        return iscrizioniDi(fruitore).stream()
                .filter(i -> i.visita().stato().aperta() && i.visita().data().isAfter(oggi))
                .toList();
    }

    /** @return l'iscrizione registrata, con il codice da presentare il giorno della visita */
    public Iscrizione iscrivi(Fruitore fruitore, Visita visita, int persone) {
        if (!raccoltaAperta()) {
            throw new EccezioneDominio("err.iscrizione.raccolta_chiusa");
        }
        if (!YearMonth.from(visita.data()).equals(mesePiano())) {
            throw new EccezioneDominio("err.iscrizione.visita_non_prenotabile", visita.stato());
        }
        Iscrizione iscrizione = visita.nuovaIscrizione(nuovoCodice(), fruitore, persone, maxPersonePerIscrizione(), oggi());
        StatoVisita dopo = visita.statoDopoIscrizione(iscrizione);
        persistenza.database().inTransazione(c -> {
            persistenza.iscrizioni().inserisci(c, iscrizione);
            if (dopo != visita.stato()) {
                persistenza.visite().aggiornaStato(c, visita, dopo);
            }
        });
        visita.registra(iscrizione);
        return iscrizione;
    }

    public void disdici(Fruitore fruitore, Iscrizione iscrizione) {
        if (iscrizione.fruitore() != fruitore) {
            throw new EccezioneDominio("err.disdetta.non_propria");
        }
        Visita visita = iscrizione.visita();
        visita.verificaDisdetta(iscrizione, oggi());
        StatoVisita dopo = visita.statoDopoDisdetta();
        persistenza.database().inTransazione(c -> {
            persistenza.iscrizioni().elimina(c, iscrizione);
            if (dopo != visita.stato()) {
                persistenza.visite().aggiornaStato(c, visita, dopo);
            }
        });
        visita.rimuovi(iscrizione);
    }

    private String nuovoCodice() {
        String codice;
        do {
            StringBuilder sb = new StringBuilder("VG-");
            for (int i = 0; i < LUNGHEZZA_CODICE; i++) {
                sb.append(ALFABETO.charAt(random.nextInt(ALFABETO.length())));
            }
            codice = sb.toString();
        } while (sistema.archivio().codiceInUso(codice));
        return codice;
    }
}
