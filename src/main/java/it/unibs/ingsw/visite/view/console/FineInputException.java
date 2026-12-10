package it.unibs.ingsw.visite.view.console;

/** L'input è terminato (Ctrl+D, fine del file rediretto): l'applicazione si chiude in modo ordinato. */
public final class FineInputException extends RuntimeException {

    public FineInputException() {
        super("fine dell'input");
    }
}
