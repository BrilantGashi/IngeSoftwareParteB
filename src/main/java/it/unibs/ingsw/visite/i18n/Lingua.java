package it.unibs.ingsw.visite.i18n;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/** Lingue disponibili per l'interfaccia. Il nome è sempre mostrato nella lingua stessa. */
public enum Lingua {
    ITALIANO("it", Locale.ITALIAN, "Italiano", Set.of("it", "ita", "italiano", "italian")),
    INGLESE("en", Locale.ENGLISH, "English", Set.of("en", "eng", "english", "inglese"));

    private final String codice;
    private final Locale locale;
    private final String nomeNativo;
    private final Set<String> alias;

    Lingua(String codice, Locale locale, String nomeNativo, Set<String> alias) {
        this.codice = codice;
        this.locale = locale;
        this.nomeNativo = nomeNativo;
        this.alias = alias;
    }

    public String codice() {
        return codice;
    }

    public Locale locale() {
        return locale;
    }

    public String nomeNativo() {
        return nomeNativo;
    }

    /** Riconosce una lingua da codice o nome ("it", "en", "English", "italiano"...). */
    public static Optional<Lingua> da(String testo) {
        if (testo == null) {
            return Optional.empty();
        }
        String t = testo.strip().toLowerCase(Locale.ROOT);
        return Arrays.stream(values()).filter(l -> l.alias.contains(t)).findFirst();
    }

    /** Lingua predefinita: italiano se il sistema operativo è in italiano, altrimenti inglese. */
    public static Lingua predefinita() {
        return "it".equals(Locale.getDefault().getLanguage()) ? ITALIANO : INGLESE;
    }
}
