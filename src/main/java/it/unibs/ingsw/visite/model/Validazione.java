package it.unibs.ingsw.visite.model;

import java.util.Locale;
import java.util.regex.Pattern;

/** Controlli sui dati in ingresso condivisi dalle entità del dominio. */
public final class Validazione {

    public static final int MAX_NOME = 100;
    public static final int MAX_TESTO = 255;
    public static final int MAX_DESCRIZIONE = 1000;
    public static final int MIN_USERNAME = 3;
    public static final int MAX_USERNAME = 30;
    public static final int MIN_PASSWORD = 4;
    public static final int MAX_PASSWORD = 64;

    private static final Pattern USERNAME = Pattern.compile("[a-z0-9._-]+");
    private static final Pattern SPAZI = Pattern.compile("\\s+");

    private Validazione() {
    }

    /**
     * Ripulisce un testo (spazi iniziali/finali e ripetuti) e verifica che non sia vuoto né troppo lungo.
     *
     * @param campo chiave dell'etichetta del campo, usata nel messaggio d'errore
     */
    public static String testo(String valore, String campo, int lunghezzaMassima) {
        String pulito = valore == null ? "" : SPAZI.matcher(valore.strip()).replaceAll(" ");
        if (pulito.isEmpty()) {
            throw new EccezioneDominio("err.campo.obbligatorio", new Etichetta(campo));
        }
        if (pulito.length() > lunghezzaMassima) {
            throw new EccezioneDominio("err.campo.troppo_lungo", new Etichetta(campo), lunghezzaMassima);
        }
        return pulito;
    }

    /** Come {@link #testo} ma ammette il valore vuoto (restituito come stringa vuota). */
    public static String testoOpzionale(String valore, String campo, int lunghezzaMassima) {
        if (valore == null || valore.isBlank()) {
            return "";
        }
        return testo(valore, campo, lunghezzaMassima);
    }

    /** Normalizza uno username (minuscolo, senza spazi) verificandone il formato. */
    public static String username(String valore) {
        String u = normalizzaUsername(valore);
        if (u.length() < MIN_USERNAME || u.length() > MAX_USERNAME || !USERNAME.matcher(u).matches()) {
            throw new EccezioneDominio("err.username.formato", MIN_USERNAME, MAX_USERNAME);
        }
        return u;
    }

    /** Verifica che la password abbia una lunghezza accettabile e non inizi o finisca con spazi. */
    public static String password(String valore) {
        if (valore == null || valore.length() < MIN_PASSWORD || valore.length() > MAX_PASSWORD) {
            throw new EccezioneDominio("err.password.lunghezza", MIN_PASSWORD, MAX_PASSWORD);
        }
        if (!valore.equals(valore.strip())) {
            throw new EccezioneDominio("err.password.spazi");
        }
        return valore;
    }

    public static String normalizzaUsername(String valore) {
        return valore == null ? "" : valore.strip().toLowerCase(Locale.ROOT);
    }

    /** Confronto tra nomi che ignora maiuscole/minuscole e spazi superflui. */
    public static boolean stessoNome(String a, String b) {
        return chiaveNome(a).equals(chiaveNome(b));
    }

    static String chiaveNome(String s) {
        return s == null ? "" : SPAZI.matcher(s.strip()).replaceAll(" ").toLowerCase(Locale.ROOT);
    }
}
