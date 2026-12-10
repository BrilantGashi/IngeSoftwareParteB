package it.unibs.ingsw.visite.view.console;

/**
 * Canale di ingresso/uscita a righe. Astrae il terminale reale così che l'interfaccia possa essere
 * pilotata da uno script nei test (Protected Variations).
 */
public interface Terminale {

    /**
     * @return la riga letta, senza terminatore
     * @throws FineInputException se l'input è terminato
     */
    String leggiRiga();

    /** Legge una password senza mostrarla a schermo, quando il terminale lo consente. */
    String leggiPassword();

    /** Scrive il testo senza andare a capo. */
    void scrivi(String testo);

    default void scriviRiga(String testo) {
        scrivi(testo + System.lineSeparator());
    }
}
