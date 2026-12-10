package it.unibs.ingsw.visite.model;

import java.util.Objects;

/**
 * Radice del modello di dominio: raccoglie utenti, corpo dati, calendario delle date precluse,
 * archivio delle visite, stato del ciclo mensile e parametri.
 * Lo stato in memoria è sempre allineato al database: i servizi salvano prima e aggiornano poi.
 */
public final class Sistema {

    private final RegistroUtenti utenti = new RegistroUtenti();
    private final CorpoDati corpoDati = new CorpoDati();
    private final Calendario calendario = new Calendario();
    private final ArchivioVisite archivio = new ArchivioVisite();
    private CicloMensile ciclo;
    private ParametriSistema parametri;

    public RegistroUtenti utenti() {
        return utenti;
    }

    public CorpoDati corpoDati() {
        return corpoDati;
    }

    public Calendario calendario() {
        return calendario;
    }

    public ArchivioVisite archivio() {
        return archivio;
    }

    /** Vero dopo la configurazione iniziale (ambito, parametri e corpo dati). */
    public boolean configurato() {
        return corpoDati.ambitoDefinito() && ciclo != null && parametri != null;
    }

    /** @pre configurato() */
    public CicloMensile ciclo() {
        if (ciclo == null) {
            throw new IllegalStateException("sistema non ancora configurato");
        }
        return ciclo;
    }

    public void impostaCiclo(CicloMensile nuovo) {
        this.ciclo = Objects.requireNonNull(nuovo, "ciclo");
    }

    /** @pre configurato() */
    public ParametriSistema parametri() {
        if (parametri == null) {
            throw new IllegalStateException("sistema non ancora configurato");
        }
        return parametri;
    }

    public void impostaParametri(ParametriSistema nuovi) {
        this.parametri = Objects.requireNonNull(nuovi, "parametri");
    }
}
