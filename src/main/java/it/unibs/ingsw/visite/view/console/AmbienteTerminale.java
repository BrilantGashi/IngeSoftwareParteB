package it.unibs.ingsw.visite.view.console;

import java.io.Console;
import java.io.PrintStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/** Rileva le capacità del terminale: codifica dei caratteri, colori ANSI, larghezza. */
public final class AmbienteTerminale {

    public static final int LARGHEZZA_PREDEFINITA = 100;
    private static final int LARGHEZZA_MINIMA = 60;
    private static final int LARGHEZZA_MASSIMA = 160;
    private static final String CARATTERI_UNICODE = "╭─╮│╰╯├┤┬┴┼•›→✔✘●○▶…×█╗═";

    private AmbienteTerminale() {
    }

    /** Vero se l'applicazione è collegata a un terminale interattivo (non a un file o a una pipe). */
    public static boolean interattivo() {
        Console console = System.console();
        if (console == null) {
            return false;
        }
        try {
            // Java 22+: System.console() esiste anche con input rediretto, isTerminal() dice la verità
            Object terminale = Console.class.getMethod("isTerminal").invoke(console);
            return Boolean.TRUE.equals(terminale);
        } catch (ReflectiveOperationException e) {
            return true;
        }
    }

    /** Codifica effettivamente usata dallo standard output. */
    public static Charset charsetUscita() {
        for (String proprieta : List.of("stdout.encoding", "sun.stdout.encoding")) {
            Charset c = charset(System.getProperty(proprieta));
            if (c != null) {
                return c;
            }
        }
        try {
            Object c = PrintStream.class.getMethod("charset").invoke(System.out);
            if (c instanceof Charset charset) {
                return charset;
            }
        } catch (ReflectiveOperationException e) {
            // Java 17: PrintStream.charset() non esiste ancora
        }
        Charset nativo = charset(System.getProperty("native.encoding"));
        return nativo != null ? nativo : Charset.defaultCharset();
    }

    /** Codifica dello standard input quando non è un terminale (file o pipe). */
    public static Charset charsetIngresso() {
        Charset c = charset(System.getProperty("stdin.encoding"));
        return c != null ? c : StandardCharsets.UTF_8;
    }

    public static boolean supportaUnicode(Charset charset) {
        return charset.newEncoder().canEncode(CARATTERI_UNICODE);
    }

    /** Colori attivi se l'uscita è un terminale, non è "dumb" e non è impostata NO_COLOR (https://no-color.org). */
    public static boolean supportaColori(Map<String, String> ambiente) {
        if (ambiente.containsKey("NO_COLOR") || !interattivo()) {
            return false;
        }
        String term = ambiente.getOrDefault("TERM", "");
        if ("dumb".equals(term)) {
            return false;
        }
        if (windows()) {
            return ambiente.containsKey("WT_SESSION") || ambiente.containsKey("ANSICON")
                    || "ON".equalsIgnoreCase(ambiente.get("ConEmuANSI")) || !term.isEmpty();
        }
        return true;
    }

    /** Larghezza del terminale: variabile COLUMNS, poi {@code stty size}, altrimenti 100 colonne. */
    public static int larghezza(Map<String, String> ambiente) {
        Integer colonne = intero(ambiente.get("COLUMNS"));
        if (colonne == null && interattivo() && !windows()) {
            colonne = larghezzaDaStty();
        }
        int valore = colonne == null ? LARGHEZZA_PREDEFINITA : colonne;
        return Math.max(LARGHEZZA_MINIMA, Math.min(LARGHEZZA_MASSIMA, valore));
    }

    private static Integer larghezzaDaStty() {
        try {
            Process p = new ProcessBuilder("sh", "-c", "stty size < /dev/tty").redirectErrorStream(true).start();
            if (!p.waitFor(500, TimeUnit.MILLISECONDS)) {
                p.destroyForcibly();
                return null;
            }
            String[] parti = new String(p.getInputStream().readAllBytes(), StandardCharsets.US_ASCII).strip().split("\\s+");
            return parti.length == 2 ? intero(parti[1]) : null;
        } catch (Exception e) {
            return null;
        }
    }

    private static boolean windows() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("windows");
    }

    private static Integer intero(String valore) {
        if (valore == null) {
            return null;
        }
        try {
            int n = Integer.parseInt(valore.strip());
            return n > 0 ? n : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Charset charset(String nome) {
        if (nome == null || nome.isBlank()) {
            return null;
        }
        try {
            return Charset.forName(nome);
        } catch (RuntimeException e) {
            return null;
        }
    }
}
