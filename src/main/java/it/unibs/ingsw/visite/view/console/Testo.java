package it.unibs.ingsw.visite.view.console;

import java.nio.charset.CharsetEncoder;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** Utilità per misurare, allineare e spezzare testo che può contenere sequenze di stile ANSI. */
public final class Testo {

    private static final Pattern ANSI = Pattern.compile("\u001B\\[[0-9;]*m");
    private static final char SPAZIO_INDIVISIBILE = '\u00A0';

    /** Sostituti ASCII, carattere per carattere, dei simboli tipografici più comuni nei testi. */
    private static final Map<Integer, Character> SOSTITUTI = Map.ofEntries(
            Map.entry((int) '·', '-'), Map.entry((int) '…', '.'), Map.entry((int) '–', '-'),
            Map.entry((int) '—', '-'), Map.entry((int) '«', '"'), Map.entry((int) '»', '"'),
            Map.entry((int) '“', '"'), Map.entry((int) '”', '"'), Map.entry((int) '‘', '\''),
            Map.entry((int) '’', '\''), Map.entry((int) '×', 'x'), Map.entry((int) '€', 'E'),
            Map.entry((int) SPAZIO_INDIVISIBILE, ' '));

    private Testo() {
    }

    public static String senzaStile(String testo) {
        return ANSI.matcher(testo).replaceAll("");
    }

    /** Larghezza visibile (in caratteri) del testo, ignorando le sequenze di stile. */
    public static int larghezza(String testo) {
        String semplice = senzaStile(testo);
        return semplice.codePointCount(0, semplice.length());
    }

    /** Porta il testo alla larghezza indicata: aggiunge spazi o lo tronca (perdendo lo stile) con l'ellissi. */
    public static String adatta(String testo, int larghezza, Allineamento allineamento, String ellissi) {
        String risultato = testo;
        if (larghezza(risultato) > larghezza) {
            risultato = tronca(senzaStile(risultato), larghezza, ellissi);
        }
        int spazi = Math.max(0, larghezza - larghezza(risultato));
        return switch (allineamento) {
            case SINISTRA -> risultato + " ".repeat(spazi);
            case DESTRA -> " ".repeat(spazi) + risultato;
            case CENTRO -> " ".repeat(spazi / 2) + risultato + " ".repeat(spazi - spazi / 2);
        };
    }

    public static String tronca(String testo, int larghezza, String ellissi) {
        int lunghezza = testo.codePointCount(0, testo.length());
        if (lunghezza <= larghezza) {
            return testo;
        }
        int spazioEllissi = ellissi.codePointCount(0, ellissi.length());
        if (larghezza <= spazioEllissi) {
            return primi(testo, larghezza);
        }
        return primi(testo, larghezza - spazioEllissi).stripTrailing() + ellissi;
    }

    private static String primi(String testo, int caratteri) {
        return testo.substring(0, testo.offsetByCodePoints(0, caratteri));
    }

    /**
     * Spezza un testo semplice in righe di al più {@code larghezza} caratteri, andando a capo tra le
     * parole; solo una parola più lunga dell'intera riga viene divisa.
     */
    public static List<String> aCapo(String testo, int larghezza) {
        int limite = Math.max(1, larghezza);
        List<String> righe = new ArrayList<>();
        StringBuilder riga = new StringBuilder();
        for (String parola : testo.strip().split("\\s+")) {
            if (parola.isEmpty()) {
                continue;
            }
            while (larghezza(parola) > limite) {
                if (riga.length() > 0) {
                    righe.add(riga.toString());
                    riga.setLength(0);
                }
                righe.add(primi(parola, limite));
                parola = parola.substring(parola.offsetByCodePoints(0, limite));
            }
            if (riga.length() > 0 && larghezza(riga.toString()) + 1 + larghezza(parola) > limite) {
                righe.add(riga.toString());
                riga.setLength(0);
            }
            if (riga.length() > 0) {
                riga.append(' ');
            }
            riga.append(parola);
        }
        if (riga.length() > 0 || righe.isEmpty()) {
            righe.add(riga.toString());
        }
        return righe;
    }

    /**
     * Rende il testo stampabile con una codifica limitata (es. ASCII): ogni carattere non codificabile
     * diventa un solo carattere sostitutivo ("è" → "e", "«" → '"'), così le colonne restano allineate.
     */
    public static String traslittera(String testo, CharsetEncoder codifica) {
        if (codifica.canEncode(testo)) {
            return testo;
        }
        StringBuilder sb = new StringBuilder(testo.length());
        testo.codePoints().forEach(cp -> {
            String carattere = new String(Character.toChars(cp));
            if (codifica.canEncode(carattere)) {
                sb.append(carattere);
            } else if (SOSTITUTI.containsKey(cp)) {
                sb.append(SOSTITUTI.get(cp));
            } else {
                String base = Normalizer.normalize(carattere, Normalizer.Form.NFD).substring(0, 1);
                sb.append(codifica.canEncode(base) ? base : "?");
            }
        });
        return sb.toString();
    }

    /** Il testo non verrà spezzato andando a capo: gli spazi diventano indivisibili. */
    public static String indivisibile(String testo) {
        return testo.replace(' ', SPAZIO_INDIVISIBILE);
    }

    /** Prima lettera maiuscola (i nomi dei mesi e dei giorni in italiano sono minuscoli). */
    public static String maiuscolaIniziale(String testo) {
        if (testo == null || testo.isEmpty()) {
            return testo;
        }
        int primo = testo.codePointAt(0);
        return new StringBuilder().appendCodePoint(Character.toUpperCase(primo))
                .append(testo.substring(Character.charCount(primo))).toString();
    }
}
