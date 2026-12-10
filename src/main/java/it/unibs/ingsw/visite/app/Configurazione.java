package it.unibs.ingsw.visite.app;

import it.unibs.ingsw.visite.i18n.Lingua;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Configurazione di avvio, letta (in ordine di precedenza) da riga di comando, variabili d'ambiente
 * e file {@code config/application.properties}; per tutto il resto valgono valori predefiniti sensati:
 * senza configurare nulla l'applicazione usa un database H2 locale nella cartella {@code data/}.
 *
 * @param lingua  vuota se va chiesta all'utente
 * @param oggi    data da usare al posto di quella di sistema (per dimostrazioni e prove)
 * @param colori  vuoto per decidere automaticamente in base al terminale
 */
public record Configurazione(String dbUrl,
                             String dbUtente,
                             String dbPassword,
                             Optional<Lingua> lingua,
                             Optional<LocalDate> oggi,
                             Optional<Boolean> colori,
                             boolean ascii,
                             boolean debug,
                             boolean demo,
                             Comando comando) {

    /** Cosa deve fare l'applicazione. */
    public enum Comando { AVVIA, AIUTO, VERSIONE }

    public static final String URL_PREDEFINITO = "jdbc:h2:./data/visite-guidate;MODE=MySQL;DATABASE_TO_LOWER=TRUE";
    public static final String URL_DEMO = "jdbc:h2:mem:visite-demo;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
    public static final Path FILE_PREDEFINITO = Path.of("config", "application.properties");

    private static final Set<String> INTERRUTTORI = Set.of("color", "no-color", "ascii", "debug", "demo", "help", "version");
    private static final Set<String> CON_VALORE = Set.of("db-url", "db-user", "db-password", "lang", "today", "config");

    /** @throws EccezioneConfigurazione se un'opzione è sconosciuta o ha un valore non valido */
    public static Configurazione leggi(String[] argomenti, Map<String, String> ambiente) {
        Map<String, String> opzioni = opzioni(argomenti);
        if (opzioni.containsKey("help")) {
            return predefinita(Comando.AIUTO, linguaDa(opzioni, ambiente, new Properties()));
        }
        if (opzioni.containsKey("version")) {
            return predefinita(Comando.VERSIONE, Optional.empty());
        }
        Properties file = file(opzioni);
        boolean demo = opzioni.containsKey("demo");
        String url = primo(opzioni.get("db-url"), ambiente.get("VISITE_DB_URL"), file.getProperty("db.url"))
                .orElse(demo ? URL_DEMO : URL_PREDEFINITO);
        String utente = primo(opzioni.get("db-user"), ambiente.get("VISITE_DB_USER"), file.getProperty("db.user"))
                .orElse(url.startsWith("jdbc:h2:") ? "sa" : "");
        String password = primo(opzioni.get("db-password"), ambiente.get("VISITE_DB_PASSWORD"), file.getProperty("db.password"))
                .orElse("");
        Optional<LocalDate> oggi = primo(opzioni.get("today"), ambiente.get("VISITE_TODAY")).map(Configurazione::data);
        Optional<Boolean> colori = opzioni.containsKey("no-color") ? Optional.of(false)
                : opzioni.containsKey("color") ? Optional.of(true) : Optional.empty();
        return new Configurazione(url, utente, password, linguaDa(opzioni, ambiente, file), oggi, colori,
                opzioni.containsKey("ascii"), opzioni.containsKey("debug"), demo, Comando.AVVIA);
    }

    private static Configurazione predefinita(Comando comando, Optional<Lingua> lingua) {
        return new Configurazione(URL_PREDEFINITO, "sa", "", lingua, Optional.empty(), Optional.empty(),
                false, false, false, comando);
    }

    /** Accetta sia "--opzione=valore" sia "--opzione valore". */
    static Map<String, String> opzioni(String[] argomenti) {
        Map<String, String> opzioni = new LinkedHashMap<>();
        for (int i = 0; i < argomenti.length; i++) {
            String a = argomenti[i];
            if (a.equals("-h")) {
                a = "--help";
            } else if (a.equals("-v")) {
                a = "--version";
            }
            if (!a.startsWith("--")) {
                throw new EccezioneConfigurazione("err.cli.opzione_sconosciuta", a);
            }
            String[] parti = a.substring(2).split("=", 2);
            String nome = parti[0];
            if (INTERRUTTORI.contains(nome)) {
                if (parti.length > 1) {
                    throw new EccezioneConfigurazione("err.cli.senza_valore", "--" + nome);
                }
                opzioni.put(nome, "true");
            } else if (CON_VALORE.contains(nome)) {
                String valore;
                if (parti.length > 1) {
                    valore = parti[1];
                } else if (i + 1 < argomenti.length && !argomenti[i + 1].startsWith("--")) {
                    valore = argomenti[++i];
                } else {
                    throw new EccezioneConfigurazione("err.cli.valore_mancante", "--" + nome);
                }
                opzioni.put(nome, valore);
            } else {
                throw new EccezioneConfigurazione("err.cli.opzione_sconosciuta", a);
            }
        }
        return opzioni;
    }

    private static Optional<Lingua> linguaDa(Map<String, String> opzioni, Map<String, String> ambiente, Properties file) {
        Optional<String> valore = primo(opzioni.get("lang"), ambiente.get("VISITE_LANG"), file.getProperty("app.lang"));
        if (valore.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(Lingua.da(valore.get())
                .orElseThrow(() -> new EccezioneConfigurazione("err.cli.lingua", valore.get())));
    }

    private static LocalDate data(String testo) {
        try {
            return LocalDate.parse(testo.strip());
        } catch (DateTimeParseException e) {
            throw new EccezioneConfigurazione("err.cli.data", testo);
        }
    }

    /** Il file indicato con --config deve esistere; quello predefinito è facoltativo. */
    private static Properties file(Map<String, String> opzioni) {
        Properties proprieta = new Properties();
        Path percorso = opzioni.containsKey("config") ? Path.of(opzioni.get("config")) : FILE_PREDEFINITO;
        if (!Files.isRegularFile(percorso)) {
            if (opzioni.containsKey("config")) {
                throw new EccezioneConfigurazione("err.cli.file_config", percorso);
            }
            return proprieta;
        }
        try (Reader reader = Files.newBufferedReader(percorso, StandardCharsets.UTF_8)) {
            proprieta.load(reader);
            return proprieta;
        } catch (IOException | IllegalArgumentException e) {
            throw new EccezioneConfigurazione("err.cli.file_config", percorso);
        }
    }

    private static Optional<String> primo(String... valori) {
        return Stream.of(valori).filter(v -> v != null && !v.isBlank()).map(String::strip).findFirst();
    }
}
