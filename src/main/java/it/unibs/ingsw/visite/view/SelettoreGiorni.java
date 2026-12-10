package it.unibs.ingsw.visite.view;

import it.unibs.ingsw.visite.view.console.CalendarioMensile;
import it.unibs.ingsw.visite.view.console.CalendarioMensile.Marca;
import it.unibs.ingsw.visite.view.console.Console;
import it.unibs.ingsw.visite.view.console.Testo;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * Selezione interattiva di giorni su un calendario mensile: l'utente digita i giorni da aggiungere
 * o togliere ("3 10-14"), "tutti" o "nessuno", e conferma con Invio. Usato per le disponibilità
 * dei volontari e per le date precluse.
 */
public final class SelettoreGiorni extends VistaBase {

    private static final Set<String> TUTTI = Set.of("tutti", "all");
    private static final Set<String> NESSUNO = Set.of("nessuno", "none");

    public SelettoreGiorni(Console console) {
        super(console);
    }

    /** Parametri della selezione. */
    public record Richiesta(YearMonth mese,
                            Set<LocalDate> selezionabili,
                            Set<LocalDate> precluse,
                            Set<LocalDate> iniziali,
                            String titolo,
                            String legendaSelezionato) {
    }

    /** @return la nuova selezione, confermata con Invio */
    public SortedSet<LocalDate> seleziona(Richiesta r) {
        SortedSet<LocalDate> selezione = new TreeSet<>(r.iniziali());
        console.sezione(r.titolo());
        nota("selettore.istruzioni");
        while (true) {
            mostra(r.mese(), r.selezionabili(), r.precluse(), selezione, r.legendaSelezionato());
            String risposta = console.leggi(t("selettore.domanda")).toLowerCase(Locale.ROOT);
            if (risposta.isEmpty()) {
                return selezione;
            }
            if (TUTTI.contains(risposta)) {
                selezione.addAll(r.selezionabili());
                continue;
            }
            if (NESSUNO.contains(risposta)) {
                selezione.clear();
                continue;
            }
            Optional<SortedSet<Integer>> giorni = Console.selezione(risposta, 1, r.mese().lengthOfMonth());
            if (giorni.isEmpty()) {
                console.errore(t("err.input.selezione", 1, r.mese().lengthOfMonth()));
                continue;
            }
            List<Integer> nonAmmessi = new ArrayList<>();
            for (int g : giorni.get()) {
                LocalDate data = r.mese().atDay(g);
                if (!r.selezionabili().contains(data)) {
                    nonAmmessi.add(g);
                } else if (!selezione.remove(data)) {
                    selezione.add(data);
                }
            }
            if (!nonAmmessi.isEmpty()) {
                avviso("selettore.non_ammessi",
                        nonAmmessi.stream().map(String::valueOf).collect(Collectors.joining(", ")));
            }
        }
    }

    /** Calendario in sola lettura. */
    public void mostra(YearMonth mese, Set<LocalDate> selezionabili, Set<LocalDate> precluse,
                       Set<LocalDate> selezionati, String legendaSelezionato) {
        List<String> righe = CalendarioMensile.righe(mese, d -> {
            if (selezionati.contains(d)) {
                return Marca.SELEZIONATO;
            }
            if (precluse.contains(d)) {
                return Marca.PRECLUSO;
            }
            return selezionabili.contains(d) ? Marca.SELEZIONABILE : Marca.NON_SELEZIONABILE;
        }, msg().locale(), stile(), console.simboli());
        console.riga();
        console.riquadro(Testo.maiuscolaIniziale(msg().mese(mese)), righe);
        String legenda = stile().verdeGrassetto("12" + console.simboli().spunta()) + " " + legendaSelezionato
                + "   " + stile().grassetto("12") + " " + t("selettore.legenda.selezionabile")
                + "   " + stile().grigio("12") + " " + t("selettore.legenda.non_selezionabile")
                + "   " + stile().rosso("12" + console.simboli().precluso()) + " " + t("selettore.legenda.preclusa");
        console.scrivi(legenda);
        console.scrivi(stile().attenuato(t("selettore.conteggio", selezionati.size(), selezionabili.size())));
    }
}
