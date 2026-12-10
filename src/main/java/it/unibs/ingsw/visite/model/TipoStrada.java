package it.unibs.ingsw.visite.model;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/** Denominazioni urbanistiche ammesse negli indirizzi. Sono nomi propri italiani: non vengono tradotti. */
public enum TipoStrada {
    VIA("Via"),
    VIALE("Viale"),
    PIAZZA("Piazza"),
    PIAZZALE("Piazzale"),
    PIAZZETTA("Piazzetta"),
    CORSO("Corso"),
    LARGO("Largo"),
    VICOLO("Vicolo"),
    CONTRADA("Contrada"),
    STRADA("Strada"),
    LUNGOLAGO("Lungolago"),
    LOCALITA("Località");

    private final String etichetta;

    TipoStrada(String etichetta) {
        this.etichetta = etichetta;
    }

    public String etichetta() {
        return etichetta;
    }

    /** Riconosce il tipo di strada da un testo ("piazza", "Località", "LOCALITA"...). */
    public static Optional<TipoStrada> da(String testo) {
        if (testo == null) {
            return Optional.empty();
        }
        String t = senzaAccenti(testo.strip()).toUpperCase(Locale.ROOT);
        return Arrays.stream(values())
                .filter(ts -> ts.name().equals(t) || senzaAccenti(ts.etichetta).toUpperCase(Locale.ROOT).equals(t))
                .findFirst();
    }

    private static String senzaAccenti(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }
}
