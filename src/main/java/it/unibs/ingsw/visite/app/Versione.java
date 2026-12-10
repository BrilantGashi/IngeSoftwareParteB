package it.unibs.ingsw.visite.app;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/** Versione dell'applicazione, scritta da Maven in {@code /app/versione.properties} durante la build. */
public final class Versione {

    private static final String SCONOSCIUTA = "dev";
    private static final String CORRENTE = leggi();

    private Versione() {
    }

    public static String corrente() {
        return CORRENTE;
    }

    private static String leggi() {
        try (InputStream in = Versione.class.getResourceAsStream("/app/versione.properties")) {
            if (in == null) {
                return SCONOSCIUTA;
            }
            Properties p = new Properties();
            p.load(in);
            String versione = p.getProperty("versione", SCONOSCIUTA);
            return versione.startsWith("${") ? SCONOSCIUTA : versione;
        } catch (IOException e) {
            return SCONOSCIUTA;
        }
    }
}
