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

    private String esempio(Marca marca) {
        return CalendarioMensile.cella(12, marca, stile(), console.simboli()).stripTrailing() + " ";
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
        // la legenda spiega solo i contrassegni che compaiono davvero nel mese
        List<String> legenda = new ArrayList<>();
        legenda.add(esempio(Marca.SELEZIONATO) + legendaSelezionato);
        boolean tuttiSelezionabili = true;
        boolean conPrecluse = false;
        for (LocalDate d = mese.atDay(1); !d.isAfter(mese.atEndOfMonth()); d = d.plusDays(1)) {
            conPrecluse |= precluse.contains(d) && !selezionati.contains(d);
            tuttiSelezionabili &= selezionabili.contains(d) || precluse.contains(d);
        }
        if (!tuttiSelezionabili) {
            legenda.add(esempio(Marca.SELEZIONABILE) + t("selettore.legenda.selezionabile"));
            legenda.add(esempio(Marca.NON_SELEZIONABILE) + t("selettore.legenda.non_selezionabile"));
        }
        if (conPrecluse) {
            legenda.add(esempio(Marca.PRECLUSO) + t("selettore.legenda.preclusa"));
        }
        console.scrivi(stile().attenuato(t("selettore.legenda")) + " " + String.join("  ", legenda));
        console.scrivi(stile().attenuato(t("selettore.conteggio", selezionati.size(), selezionabili.size())));
    }
}
