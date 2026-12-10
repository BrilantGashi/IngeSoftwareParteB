package it.unibs.ingsw.visite.view.console;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Utilità per misurare, allineare e spezzare testo che può contenere sequenze di stile ANSI. */
public final class Testo {

    private static final Pattern ANSI = Pattern.compile("\u001B\\[[0-9;]*m");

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

    /** Spezza un testo semplice in righe di al più {@code larghezza} caratteri, senza dividere le parole. */
    public static List<String> aCapo(String testo, int larghezza) {
        List<String> righe = new ArrayList<>();
        StringBuilder riga = new StringBuilder();
        for (String parola : testo.strip().split("\\s+")) {
            if (parola.isEmpty()) {
                continue;
            }
            if (riga.length() > 0 && larghezza(riga.toString()) + 1 + larghezza(parola) > larghezza) {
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
