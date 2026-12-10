package it.unibs.ingsw.visite.view;

import it.unibs.ingsw.visite.model.Iscrizione;
import it.unibs.ingsw.visite.model.TipoVisita;
import it.unibs.ingsw.visite.model.Visita;
import it.unibs.ingsw.visite.view.console.Console;

import java.time.YearMonth;
import java.util.List;
import java.util.stream.Collectors;

/** Schermate del volontario: tipi di visita assegnati, disponibilità e visite da guidare. */
public final class VistaVolontario extends VistaBase {

    public VistaVolontario(Console console) {
        super(console);
    }

    public void tipiAssegnati(List<TipoVisita> tipi) {
        console.sezione(t("volontario.tipi.titolo"));
        tipiVisita(tipi, false);
    }

    public void raccoltaChiusa(YearMonth mese) {
        avviso("volontario.raccolta_chiusa", mese);
    }

    public void nessunGiornoSelezionabile(YearMonth mese) {
        avviso("volontario.nessun_giorno", mese);
    }

    public void disponibilitaSalvate(YearMonth mese, int giorni) {
        successo("volontario.disponibilita_salvate", msg().plurale("conteggio.giorni", giorni), mese);
    }

    /** Visite assegnate al volontario, con i codici di prenotazione da controllare all'incontro. */
    public void visiteAssegnate(List<Visita> visite) {
        console.sezione(t("volontario.visite.titolo"));
        if (visite.isEmpty()) {
            nota("visite.nessuna");
            return;
        }
        visite(visite, false);
        List<Visita> conIscrizioni = visite.stream().filter(v -> !v.iscrizioni().isEmpty()).toList();
        if (conIscrizioni.isEmpty()) {
            return;
        }
        console.riga();
        console.scrivi(stile().grassetto(t("volontario.codici")));
        for (Visita v : conIscrizioni) {
            String codici = v.iscrizioni().stream()
                    .map(i -> stile().ciano(i.codice()) + stile().attenuato(" ×" + i.numeroPersone()))
                    .collect(Collectors.joining("  "));
            console.elenco(List.of(msg().data(v.data()) + " " + msg().ora(v.tipo().oraInizio()) + "  "
                    + v.tipo().titolo() + stile().attenuato(" · " + plurale(v)) + "  " + codici));
        }
    }

    private String plurale(Visita v) {
        return msg().plurale("conteggio.persone", v.iscrizioni().stream().mapToInt(Iscrizione::numeroPersone).sum());
    }
}
