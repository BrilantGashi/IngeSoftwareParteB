package it.unibs.ingsw.visite.view.console;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

/** Disegna la griglia di un mese (settimane da lunedì a domenica) con un contrassegno per ogni giorno. */
public final class CalendarioMensile {

    /** Come mostrare un giorno. */
    public enum Marca {
        /** Scelto dall'utente (es. disponibilità dichiarata, data preclusa). */
        SELEZIONATO,
        /** Può essere scelto. */
        SELEZIONABILE,
        /** Non può essere scelto. */
        NON_SELEZIONABILE,
        /** Data preclusa (mostrata ma non selezionabile). */
        PRECLUSO
    }

    private static final int LARGHEZZA_CELLA = 4;

    private CalendarioMensile() {
    }

    /** @return le righe della griglia (intestazione con i giorni della settimana + settimane) */
    public static List<String> righe(YearMonth mese, Function<LocalDate, Marca> marca, Locale locale,
                                     Stile stile, Simboli simboli) {
        List<String> righe = new ArrayList<>();
        StringBuilder intestazione = new StringBuilder();
        for (DayOfWeek giorno : DayOfWeek.values()) {
            String nome = Testo.maiuscolaIniziale(giorno.getDisplayName(TextStyle.SHORT, locale));
            String abbreviato = nome.substring(0, Math.min(2, nome.length()));
            String cella = Testo.adatta(abbreviato, LARGHEZZA_CELLA, Allineamento.SINISTRA, "");
            boolean festivo = giorno == DayOfWeek.SATURDAY || giorno == DayOfWeek.SUNDAY;
            intestazione.append(festivo ? stile.ciano(cella) : stile.grassetto(cella));
        }
        righe.add(intestazione.toString());

        StringBuilder settimana = new StringBuilder();
        int vuote = mese.atDay(1).getDayOfWeek().getValue() - 1;
        settimana.append(" ".repeat(vuote * LARGHEZZA_CELLA));
        for (int g = 1; g <= mese.lengthOfMonth(); g++) {
            LocalDate data = mese.atDay(g);
            settimana.append(cella(g, marca.apply(data), stile, simboli));
            if (data.getDayOfWeek() == DayOfWeek.SUNDAY) {
                righe.add(settimana.toString());
                settimana.setLength(0);
            }
        }
        if (settimana.length() > 0) {
            righe.add(settimana.toString());
        }
        return righe;
    }

    /** Un giorno della griglia, largo quattro caratteri: numero, contrassegno e spazio. */
    public static String cella(int giorno, Marca marca, Stile stile, Simboli simboli) {
        String numero = String.format("%2d", giorno);
        return switch (marca) {
            case SELEZIONATO -> stile.verdeGrassetto(numero + simboli.spunta()) + " ";
            case SELEZIONABILE -> stile.grassetto(numero) + "  ";
            // senza colori il grigio non si vede: serve un contrassegno
            case NON_SELEZIONABILE -> stile.attivo() ? stile.grigio(numero) + "  " : numero + simboli.inattivo() + " ";
            case PRECLUSO -> stile.rosso(numero + simboli.precluso()) + " ";
        };
    }
}
