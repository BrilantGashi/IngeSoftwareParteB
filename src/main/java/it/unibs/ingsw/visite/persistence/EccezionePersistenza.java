package it.unibs.ingsw.visite.persistence;

import it.unibs.ingsw.visite.model.Localizzabile;

/**
 * Errore dello strato di persistenza tradotto in un messaggio comprensibile per l'utente.
 * La causa tecnica ({@link java.sql.SQLException}) resta disponibile per la modalità debug.
 */
public class EccezionePersistenza extends RuntimeException implements Localizzabile {

    private final String chiave;
    private final transient Object[] argomenti;

    public EccezionePersistenza(String chiave, Throwable causa, Object... argomenti) {
        super(chiave + (causa != null ? ": " + causa.getMessage() : ""), causa);
        this.chiave = chiave;
        this.argomenti = argomenti.clone();
    }

    @Override
    public String chiave() {
        return chiave;
    }

    @Override
    public Object[] argomenti() {
        return argomenti.clone();
    }
}
