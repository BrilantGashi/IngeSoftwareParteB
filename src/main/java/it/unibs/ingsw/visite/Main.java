package it.unibs.ingsw.visite;

import it.unibs.ingsw.visite.app.Applicazione;

/**
 * Punto di ingresso: {@code java -jar visite-guidate.jar [opzioni]}.
 * Le opzioni disponibili si vedono con {@code --help}.
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        int codice = new Applicazione().esegui(args);
        System.exit(codice);
    }
}
