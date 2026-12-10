package it.unibs.ingsw.visite.i18n;

import it.unibs.ingsw.visite.model.Localizzabile;
import it.unibs.ingsw.visite.model.Periodo;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.Month;
import java.time.MonthDay;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Collection;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * Testi dell'interfaccia nella lingua corrente, letti da {@code /i18n/messages_<codice>.properties} (UTF-8).
 * <p>
 * I segnaposto sono {@code {0}}, {@code {1}}, ...: gli argomenti vengono formattati secondo la lingua
 * (date, mesi, giorni della settimana, orari) e quelli {@link Localizzabile} vengono tradotti a loro volta.
 * Si è evitato {@link java.text.MessageFormat} perché tratta l'apostrofo come carattere speciale,
 * una trappola continua per i testi italiani ("l'utente", "dell'ambito").
 * <p>
 * La lingua può essere cambiata in qualsiasi momento: tutte le View leggono i testi da qui.
 */
public final class Messaggi {

    private static final String PERCORSO = "/i18n/messages_%s.properties";

    private final Map<Lingua, Properties> cache = new EnumMap<>(Lingua.class);
    private Lingua lingua;
    private Properties testi;
    private DateTimeFormatter formatoData;
    private DateTimeFormatter formatoDataLunga;
    private DateTimeFormatter formatoGiornoMese;
    private DateTimeFormatter formatoOra;

    public Messaggi(Lingua lingua) {
        imposta(lingua);
    }

    public void imposta(Lingua nuova) {
        this.lingua = Objects.requireNonNull(nuova, "lingua");
        this.testi = cache.computeIfAbsent(nuova, Messaggi::carica);
        Locale locale = nuova.locale();
        this.formatoData = DateTimeFormatter.ofPattern(t("fmt.data"), locale);
        this.formatoDataLunga = DateTimeFormatter.ofPattern(t("fmt.data_lunga"), locale);
        this.formatoGiornoMese = DateTimeFormatter.ofPattern(t("fmt.giorno_mese"), locale);
        this.formatoOra = DateTimeFormatter.ofPattern("HH:mm", locale);
    }

    public Lingua lingua() {
        return lingua;
    }

    public Locale locale() {
        return lingua.locale();
    }

    public boolean contiene(String chiave) {
        return testi.containsKey(chiave);
    }

    /** Tutte le chiavi definite per una lingua (usato dai test di coerenza tra le traduzioni). */
    public static Set<String> chiavi(Lingua lingua) {
        return carica(lingua).stringPropertyNames().stream().collect(Collectors.toCollection(TreeSet::new));
    }

    // ------------------------------------------------------------------ traduzione

    /** Testo della chiave con i segnaposto sostituiti. Una chiave mancante viene mostrata come {@code ‹chiave›}. */
    public String t(String chiave, Object... argomenti) {
        String modello = testi.getProperty(chiave);
        if (modello == null) {
            return "‹" + chiave + "›";
        }
        if (argomenti == null || argomenti.length == 0) {
            return modello;
        }
        String[] valori = new String[argomenti.length];
        for (int i = 0; i < argomenti.length; i++) {
            valori[i] = formatta(argomenti[i]);
        }
        return sostituisci(modello, valori);
    }

    public String t(Localizzabile localizzabile) {
        return t(localizzabile.chiave(), localizzabile.argomenti());
    }

    /** Sceglie tra {@code chiave.uno} e {@code chiave.molti} in base a {@code n}, che diventa l'argomento {0}. */
    public String plurale(String chiave, long n, Object... altri) {
        Object[] argomenti = new Object[altri.length + 1];
        argomenti[0] = n;
        System.arraycopy(altri, 0, argomenti, 1, altri.length);
        return t(chiave + (n == 1 ? ".uno" : ".molti"), argomenti);
    }

    /** Formatta un valore secondo la lingua corrente. */
    public String formatta(Object valore) {
        if (valore == null) {
            return "";
        }
        if (valore instanceof Localizzabile l) {
            return t(l);
        }
        if (valore instanceof LocalDate d) {
            return data(d);
        }
        if (valore instanceof LocalTime o) {
            return ora(o);
        }
        if (valore instanceof YearMonth m) {
            return mese(m);
        }
        if (valore instanceof DayOfWeek g) {
            return giorno(g);
        }
        if (valore instanceof MonthDay md) {
            return giornoMese(md);
        }
        if (valore instanceof Periodo p) {
            return periodo(p);
        }
        if (valore instanceof Boolean b) {
            return siNo(b);
        }
        return String.valueOf(valore);
    }

    // ------------------------------------------------------------------ date e orari

    /** Es. "mar 12/01/2027" oppure "Tue 12 Jan 2027". */
    public String data(LocalDate data) {
        return formatoData.format(data);
    }

    /** Es. "martedì 12 gennaio 2027" oppure "Tuesday 12 January 2027". */
    public String dataLunga(LocalDate data) {
        return formatoDataLunga.format(data);
    }

    public String ora(LocalTime ora) {
        return formatoOra.format(ora);
    }

    /** Es. "gennaio 2027" / "January 2027". */
    public String mese(YearMonth mese) {
        return mese.getMonth().getDisplayName(TextStyle.FULL_STANDALONE, locale()) + " " + mese.getYear();
    }

    /** Es. "lunedì" / "Monday". */
    public String giorno(DayOfWeek giorno) {
        return giorno.getDisplayName(TextStyle.FULL, locale());
    }

    /** Es. "lun" / "Mon". */
    public String giornoBreve(DayOfWeek giorno) {
        return giorno.getDisplayName(TextStyle.SHORT, locale());
    }

    /** Elenco compatto e ordinato dei giorni della settimana, es. "lun, mer, sab". */
    public String giorni(Collection<DayOfWeek> giorni) {
        if (giorni.size() == DayOfWeek.values().length) {
            return t("fmt.tutti_i_giorni");
        }
        return giorni.stream().sorted().map(this::giornoBreve).collect(Collectors.joining(", "));
    }

    public String giornoMese(MonthDay giorno) {
        return formatoGiornoMese.format(giorno);
    }

    public String periodo(Periodo periodo) {
        if (periodo.equals(Periodo.TUTTO_L_ANNO)) {
            return t("fmt.tutto_l_anno");
        }
        MonthDay inizio = periodo.inizio();
        MonthDay fine = periodo.fine();
        boolean meseIntero = inizio.getDayOfMonth() == 1 && (fine.getDayOfMonth() == fine.getMonth().maxLength()
                || fine.getMonth() == Month.FEBRUARY && fine.getDayOfMonth() == 28);
        if (meseIntero) {
            // "nov – feb" invece di "1 nov – 28 feb"
            String da = inizio.getMonth().getDisplayName(TextStyle.SHORT, locale());
            String a = fine.getMonth().getDisplayName(TextStyle.SHORT, locale());
            return inizio.getMonth() == fine.getMonth() ? da : da + " – " + a;
        }
        return giornoMese(inizio) + " – " + giornoMese(fine);
    }

    /** Es. "1 h 30 min", "45 min", "2 h". */
    public String durata(int minuti) {
        int ore = minuti / 60;
        int resto = minuti % 60;
        if (ore == 0) {
            return resto + " min";
        }
        return resto == 0 ? ore + " h" : ore + " h " + resto + " min";
    }

    public String siNo(boolean valore) {
        return t(valore ? "fmt.si" : "fmt.no");
    }

    // ------------------------------------------------------------------ supporto

    static String sostituisci(String modello, String[] valori) {
        StringBuilder sb = new StringBuilder(modello.length() + 32);
        int i = 0;
        while (i < modello.length()) {
            char c = modello.charAt(i);
            if (c == '{') {
                int chiusa = modello.indexOf('}', i);
                if (chiusa > i + 1) {
                    String indice = modello.substring(i + 1, chiusa);
                    if (indice.chars().allMatch(Character::isDigit) && indice.length() < 3) {
                        int n = Integer.parseInt(indice);
                        if (n < valori.length) {
                            sb.append(valori[n]);
                            i = chiusa + 1;
                            continue;
                        }
                    }
                }
            }
            sb.append(c);
            i++;
        }
        return sb.toString();
    }

    private static Properties carica(Lingua lingua) {
        String percorso = String.format(PERCORSO, lingua.codice());
        try (InputStream in = Messaggi.class.getResourceAsStream(percorso)) {
            if (in == null) {
                throw new IllegalStateException("file di messaggi mancante: " + percorso);
            }
            Properties p = new Properties();
            try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                p.load(reader);
            }
            return p;
        } catch (IOException e) {
            throw new UncheckedIOException("impossibile leggere " + percorso, e);
        }
    }
}
