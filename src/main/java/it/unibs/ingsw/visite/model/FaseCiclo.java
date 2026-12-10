package it.unibs.ingsw.visite.model;

import java.util.Locale;

/**
 * Fasi del ciclo mensile, nell'ordine in cui si susseguono.
 * Il mese "i" è il mese di riferimento del {@link CicloMensile}.
 */
public enum FaseCiclo implements Localizzabile {
    /** I volontari dichiarano le disponibilità per il mese i+2. */
    RACCOLTA_DISPONIBILITA,
    /** Il configuratore genera il piano delle visite del mese i+1. */
    GENERAZIONE_PIANO,
    /** Il configuratore può aggiungere o rimuovere luoghi, tipi di visita e volontari. */
    MODIFICA_CORPO_DATI,
    /** I fruitori si iscrivono alle visite del piano del mese i+1. */
    RACCOLTA_ISCRIZIONI;

    @Override
    public String chiave() {
        return "enum.fase." + name().toLowerCase(Locale.ROOT);
    }

    public FaseCiclo successiva() {
        FaseCiclo[] fasi = values();
        return fasi[(ordinal() + 1) % fasi.length];
    }
}
