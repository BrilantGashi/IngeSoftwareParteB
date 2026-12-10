package it.unibs.ingsw.visite.view;

import it.unibs.ingsw.visite.model.Iscrizione;
import it.unibs.ingsw.visite.model.TipoVisita;
import it.unibs.ingsw.visite.model.Visita;
import it.unibs.ingsw.visite.view.console.Console;
import it.unibs.ingsw.visite.view.console.Tabella;
import it.unibs.ingsw.visite.view.console.Testo;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Schermate del fruitore: programma delle visite, iscrizione e disdetta. */
public final class VistaFruitore extends VistaBase {

    public VistaFruitore(Console console) {
        super(console);
    }

    public void programma(List<Visita> visite) {
        console.sezione(t("fruitore.programma.titolo"));
        visite(visite, false);
    }

    public void raccoltaChiusa() {
        avviso("fruitore.raccolta_chiusa");
    }

    public void nessunaVisitaPrenotabile(YearMonth mese) {
        avviso("fruitore.nessuna_prenotabile", mese);
    }

    public Optional<Visita> scegliVisitaDaPrenotare(YearMonth mese, List<Visita> visite) {
        console.sezione(t("fruitore.prenota.titolo", mese));
        return scegliVisita(visite, false);
    }

    /** Scheda con tutti i dettagli utili prima di iscriversi. */
    public void dettaglio(Visita visita) {
        TipoVisita tipo = visita.tipo();
        List<String> righe = new ArrayList<>();
        Testo.aCapo(tipo.descrizione(), Math.min(70, console.larghezzaUtile() - 6))
                .forEach(r -> righe.add(stile().corsivo(r)));
        righe.add("");
        List<Map.Entry<String, String>> dati = List.of(
                Map.entry(t("dettaglio.quando"), Testo.maiuscolaIniziale(msg().dataLunga(visita.data())) + ", "
                        + orario(tipo) + stile().attenuato(" (" + msg().durata(tipo.durataMinuti()) + ")")),
                Map.entry(t("dettaglio.luogo"), visita.luogo().nome() + stile().attenuato(" · " + visita.luogo().indirizzo().formatta())),
                Map.entry(t("dettaglio.incontro"), tipo.puntoIncontro()),
                Map.entry(t("dettaglio.biglietto"), msg().siNo(tipo.bigliettoNecessario())),
                Map.entry(t("dettaglio.posti"), t("dettaglio.posti_valore", visita.postiLiberi(), tipo.maxPartecipanti(),
                        tipo.minPartecipanti())));
        int colonna = dati.stream().mapToInt(e -> Testo.larghezza(e.getKey())).max().orElse(0);
        for (Map.Entry<String, String> e : dati) {
            righe.add(stile().attenuato(Testo.adatta(e.getKey(), colonna,
                    it.unibs.ingsw.visite.view.console.Allineamento.SINISTRA, "")) + "  " + e.getValue());
        }
        console.riga();
        console.riquadro(tipo.titolo(), righe);
    }

    public int chiediPersone(int massimo) {
        return console.chiediIntero(t("fruitore.prenota.persone", massimo), 1, massimo);
    }

    public void iscrizioneConfermata(Iscrizione iscrizione) {
        console.riga();
        successo("fruitore.prenota.fatto");
        console.riquadro(null, List.of(
                t("fruitore.prenota.codice") + "  " + stile().gialloGrassetto(iscrizione.codice()),
                stile().attenuato(t("fruitore.prenota.codice_nota"))));
    }

    public void iscrizioni(List<Iscrizione> iscrizioni) {
        console.sezione(t("fruitore.iscrizioni.titolo"));
        if (iscrizioni.isEmpty()) {
            nota("fruitore.iscrizioni.nessuna");
            return;
        }
        console.tabella(tabellaIscrizioni(iscrizioni, false));
    }

    public Optional<Iscrizione> scegliIscrizioneDaDisdire(List<Iscrizione> iscrizioni) {
        console.sezione(t("fruitore.disdici.titolo"));
        if (iscrizioni.isEmpty()) {
            nota("fruitore.disdici.nessuna");
            return Optional.empty();
        }
        console.tabella(tabellaIscrizioni(iscrizioni, true));
        int scelta = console.chiediIntero(t("input.numero_o_zero"), 0, iscrizioni.size());
        return scelta == 0 ? Optional.empty() : Optional.of(iscrizioni.get(scelta - 1));
    }

    private Tabella tabellaIscrizioni(List<Iscrizione> iscrizioni, boolean numerata) {
        Tabella tabella = new Tabella();
        if (numerata) {
            tabella.colonnaNumerica("#");
        }
        tabella.colonna(t("col.codice")).colonna(t("col.data")).colonna(t("col.orario"))
                .colonnaComprimibile(t("col.visita")).colonnaComprimibile(t("col.luogo"))
                .colonnaNumerica(t("col.persone")).colonna(t("col.stato"));
        int n = 0;
        for (Iscrizione i : iscrizioni) {
            Visita v = i.visita();
            List<String> celle = new ArrayList<>();
            if (numerata) {
                celle.add(Integer.toString(++n));
            }
            celle.add(i.codice());
            celle.add(msg().data(v.data()));
            celle.add(orario(v.tipo()));
            celle.add(v.tipo().titolo());
            celle.add(v.luogo().nome());
            celle.add(Integer.toString(i.numeroPersone()));
            celle.add(etichetta(v.stato()));
            tabella.riga(celle);
        }
        return tabella;
    }

    public void disdettaEffettuata(Iscrizione iscrizione) {
        successo("fruitore.disdici.fatto", iscrizione.codice());
    }
}
