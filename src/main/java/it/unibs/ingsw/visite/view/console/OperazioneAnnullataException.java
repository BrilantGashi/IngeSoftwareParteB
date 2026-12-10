package it.unibs.ingsw.visite.view.console;

/**
 * L'utente ha digitato la parola chiave di annullamento ("annulla" / "cancel") durante un'operazione:
 * il controller interrompe l'operazione senza salvare nulla.
 */
public final class OperazioneAnnullataException extends RuntimeException {

    public OperazioneAnnullataException() {
        super("operazione annullata dall'utente");
    }
}
