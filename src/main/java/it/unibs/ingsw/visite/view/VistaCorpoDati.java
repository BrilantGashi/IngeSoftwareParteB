package it.unibs.ingsw.visite.view;

import it.unibs.ingsw.visite.model.Comune;
import it.unibs.ingsw.visite.model.DatiTipoVisita;
import it.unibs.ingsw.visite.model.EccezioneDominio;
import it.unibs.ingsw.visite.model.Indirizzo;
import it.unibs.ingsw.visite.model.Luogo;
import it.unibs.ingsw.visite.model.Periodo;
import it.unibs.ingsw.visite.model.TipoStrada;
import it.unibs.ingsw.visite.model.TipoVisita;
import it.unibs.ingsw.visite.model.Validazione;
import it.unibs.ingsw.visite.model.Volontario;
import it.unibs.ingsw.visite.service.BozzaCorpoDati;
import it.unibs.ingsw.visite.service.DatiIniziali;
import it.unibs.ingsw.visite.view.console.Console;
import it.unibs.ingsw.visite.view.console.Tabella;
import it.unibs.ingsw.visite.view.console.Testo;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.MonthDay;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.SortedSet;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/** Moduli di inserimento di luoghi, tipi di visita e volontari, e riepiloghi del corpo dati. */
public final class VistaCorpoDati extends VistaBase {

    /** Dati raccolti dal modulo del luogo. */
    public record DatiLuogo(String nome, String descrizione, Indirizzo indirizzo) {
    }

    /** Scelta del volontario da associare a un tipo di visita. */
    public sealed interface SceltaVolontario permits Esistente, Nuovo {
    }

    public record Esistente(Volontario volontario) implements SceltaVolontario {
    }

    public record Nuovo(String username, String passwordIniziale) implements SceltaVolontario {
    }

    private static final int MAX_CIVICO = 10;

    public VistaCorpoDati(Console console) {
        super(console);
    }

    // ------------------------------------------------------------------ moduli

    public DatiLuogo chiediLuogo(List<Comune> comuni) {
        console.sezione(t("form.luogo.titolo"));
        nota("input.suggerimento_annulla");
        String nome = console.chiediTesto(t("form.luogo.nome"));
        String descrizione = console.chiediTesto(t("form.luogo.descrizione"));
        console.scrivi(t("form.luogo.tipo_strada"));
        TipoStrada tipoStrada = obbligatorio(console.scegli(t("input.numero"), Arrays.asList(TipoStrada.values()),
                TipoStrada::etichetta));
        String strada = console.chiediTesto(t("form.luogo.strada"));
        String civico = chiediCivico();
        Comune comune;
        if (comuni.size() == 1) {
            comune = comuni.get(0);
        } else {
            console.scrivi(t("form.luogo.comune"));
            comune = obbligatorio(console.scegli(t("input.numero"), comuni, Comune::toString));
        }
        return new DatiLuogo(nome, descrizione, new Indirizzo(tipoStrada, strada, civico, comune));
    }

    private String chiediCivico() {
        while (true) {
            String civico = console.chiediTestoFacoltativo(t("form.luogo.civico")).orElse("");
            if (civico.length() <= MAX_CIVICO) {
                return civico;
            }
            console.errore(t("err.campo.troppo_lungo", t("campo.civico"), MAX_CIVICO));
        }
    }

    public DatiTipoVisita chiediTipoVisita(String nomeLuogo) {
        console.sezione(t("form.tipo.titolo", nomeLuogo));
        nota("input.suggerimento_annulla");
        String titolo = console.chiediTesto(t("form.tipo.nome"));
        String descrizione = console.chiediTesto(t("form.tipo.descrizione"));
        String puntoIncontro = console.chiediTesto(t("form.tipo.punto_incontro"));

        Periodo periodo = Periodo.TUTTO_L_ANNO;
        if (!console.chiediConferma(t("form.tipo.tutto_l_anno"))) {
            MonthDay inizio = console.chiediGiornoMese(t("form.tipo.periodo_dal"));
            MonthDay fine = console.chiediGiornoMese(t("form.tipo.periodo_al"));
            periodo = new Periodo(inizio, fine);
        }

        console.scrivi(t("form.tipo.giorni"));
        DayOfWeek[] giorni = DayOfWeek.values();
        for (int i = 0; i < giorni.length; i++) {
            console.scrivi(Console.MARGINE + stile().cianoGrassetto(Integer.toString(i + 1)) + "  " + Testo.maiuscolaIniziale(msg().giorno(giorni[i])));
        }
        SortedSet<Integer> scelti = console.chiediSelezione(t("input.selezione_multipla"), 1, giorni.length);
        Set<DayOfWeek> giorniScelti = EnumSet.noneOf(DayOfWeek.class);
        scelti.forEach(n -> giorniScelti.add(giorni[n - 1]));

        LocalTime inizio = chiediOraInizio();
        int durataMassima = 23 * 60 + 59 - (inizio.getHour() * 60 + inizio.getMinute());
        int durata = console.chiediIntero(t("form.tipo.durata", durataMassima), 1, durataMassima);
        boolean biglietto = console.chiediConferma(t("form.tipo.biglietto"));
        int min = console.chiediIntero(t("form.tipo.min", DatiTipoVisita.MAX_PARTECIPANTI), 1, DatiTipoVisita.MAX_PARTECIPANTI);
        int max = console.chiediIntero(t("form.tipo.max", min, DatiTipoVisita.MAX_PARTECIPANTI), min, DatiTipoVisita.MAX_PARTECIPANTI);
        return new DatiTipoVisita(titolo, descrizione, puntoIncontro, periodo, giorniScelti, inizio, durata,
                biglietto, min, max);
    }

    private LocalTime chiediOraInizio() {
        while (true) {
            LocalTime ora = console.chiediOra(t("form.tipo.ora"));
            if (ora.isBefore(LocalTime.of(23, 59))) {
                return ora;
            }
            console.errore(t("err.tipo.oltre_mezzanotte", ora, 1));
        }
    }

    /** @param disponibili volontari che si possono ancora associare al tipo di visita */
    /**
     * Chiede quale volontario associare: uno esistente oppure uno nuovo.
     *
     * @param verificaUsername controlla subito lo username di un nuovo volontario (formato e
     *                         disponibilità), così l'errore emerge prima di chiedere la password
     */
    public SceltaVolontario chiediVolontario(String titoloTipo, List<Volontario> disponibili,
                                             Consumer<String> verificaUsername) {
        console.sezione(t("form.volontario.titolo", titoloTipo));
        if (!disponibili.isEmpty()) {
            console.scrivi(t("form.volontario.come"));
            List<String> opzioni = List.of(t("form.volontario.esistente"), t("form.volontario.nuovo"));
            int scelta = opzioni.indexOf(obbligatorio(console.scegli(t("input.numero"), opzioni, s -> s)));
            if (scelta == 0) {
                console.scrivi(t("form.volontario.scegli"));
                return new Esistente(obbligatorio(console.scegli(t("input.numero"), disponibili, Volontario::username)));
            }
        }
        nota("form.volontario.regole", Validazione.MIN_USERNAME, Validazione.MAX_USERNAME);
        String username;
        while (true) {
            username = console.chiediTesto(t("form.volontario.username"));
            try {
                verificaUsername.accept(username);
                break;
            } catch (EccezioneDominio e) {
                errore(e);
            }
        }
        String password = console.chiediTestoFacoltativo(t("form.volontario.password")).orElse("");
        return new Nuovo(username, password);
    }

    public boolean altro(String chiave) {
        return console.chiediConferma(t(chiave));
    }

    public void riprova() {
        nota("form.riprova");
    }

    public String chiediComune() {
        return console.chiediTesto(t("setup.comune.nome"));
    }

    public String chiediCap() {
        while (true) {
            String cap = console.chiediTesto(t("setup.comune.cap"));
            if (cap.matches("\\d{5}")) {
                return cap;
            }
            console.errore(t("err.cap.formato", cap));
        }
    }

    // ------------------------------------------------------------------ riepiloghi

    /**
     * Riepilogo di ciò che la bozza aggiungerà al corpo dati.
     *
     * @param maxPersone presente solo nella configurazione iniziale, insieme all'ambito territoriale
     */
    public void riepilogo(BozzaCorpoDati bozza, Optional<Integer> maxPersone) {
        console.sezione(t("riepilogo.titolo"));
        List<Map.Entry<String, String>> dati = new ArrayList<>();
        if (maxPersone.isPresent()) {
            dati.add(Map.entry(t("riepilogo.ambito"), bozza.ambito().provincia() + " · "
                    + bozza.ambito().comuni().stream().map(Comune::toString).collect(Collectors.joining(", "))));
            dati.add(Map.entry(t("riepilogo.max_persone"), Integer.toString(maxPersone.get())));
        }
        if (!bozza.nuoviLuoghi().isEmpty()) {
            dati.add(Map.entry(t("riepilogo.luoghi"), bozza.nuoviLuoghi().stream().map(Luogo::nome)
                    .collect(Collectors.joining(", "))));
        }
        if (!bozza.nuoviVolontari().isEmpty()) {
            dati.add(Map.entry(t("riepilogo.volontari"), volontari(bozza.nuoviVolontari())));
        }
        if (!dati.isEmpty()) {
            console.proprieta(dati);
        }
        if (!bozza.nuoviTipi().isEmpty()) {
            console.riga();
            tipiVisita(bozza.nuoviTipi(), bozza::volontariDi);
        }
    }

    public void anteprima(DatiIniziali dati) {
        console.sezione(t("riepilogo.titolo"));
        console.proprieta(List.of(
                Map.entry(t("riepilogo.ambito"), dati.provincia() + " · "
                        + dati.comuni().stream().map(DatiIniziali.Comune::nome).collect(Collectors.joining(", "))),
                Map.entry(t("riepilogo.max_persone"), Integer.toString(dati.maxPersonePerIscrizione())),
                Map.entry(t("riepilogo.luoghi"), Integer.toString(dati.luoghi().size())),
                Map.entry(t("riepilogo.tipi"), Integer.toString(dati.numeroTipi())),
                Map.entry(t("riepilogo.volontari"), Long.toString(dati.numeroVolontari()))));
        console.riga();
        Tabella tabella = new Tabella().colonnaTesto(t("col.luogo")).colonna(t("col.comune"))
                .colonnaTesto(t("col.tipi_visita"));
        for (DatiIniziali.Luogo luogo : dati.luoghi()) {
            tabella.riga(luogo.nome(), luogo.comune(),
                    luogo.tipi().stream().map(tv -> tv.dati().titolo()).collect(Collectors.joining(", ")));
        }
        console.tabella(tabella);
    }

    private static <T> T obbligatorio(Optional<T> scelta) {
        return scelta.orElseThrow(it.unibs.ingsw.visite.view.console.OperazioneAnnullataException::new);
    }
}
