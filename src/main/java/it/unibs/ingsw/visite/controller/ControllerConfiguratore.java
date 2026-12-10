package it.unibs.ingsw.visite.controller;

import it.unibs.ingsw.visite.model.CicloMensile;
import it.unibs.ingsw.visite.model.Configuratore;
import it.unibs.ingsw.visite.model.CorpoDati;
import it.unibs.ingsw.visite.model.EffettiRimozione;
import it.unibs.ingsw.visite.model.FaseCiclo;
import it.unibs.ingsw.visite.model.Luogo;
import it.unibs.ingsw.visite.model.ParametriSistema;
import it.unibs.ingsw.visite.model.StatoVisita;
import it.unibs.ingsw.visite.model.TipoVisita;
import it.unibs.ingsw.visite.model.Visita;
import it.unibs.ingsw.visite.model.Volontario;
import it.unibs.ingsw.visite.service.BozzaCorpoDati;
import it.unibs.ingsw.visite.service.ServizioCiclo.EsitoChiusura;
import it.unibs.ingsw.visite.view.SelettoreGiorni;
import it.unibs.ingsw.visite.view.VistaConfiguratore;
import it.unibs.ingsw.visite.view.VistaConfiguratore.Cruscotto;
import it.unibs.ingsw.visite.view.console.Menu;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Casi d'uso del configuratore: consultazione, calendario, ciclo mensile e modifica del corpo dati. */
public final class ControllerConfiguratore extends ControllerBase {

    private final Configuratore utente;
    private final VistaConfiguratore vista;
    private final EditorCorpoDati editor;
    private final SelettoreGiorni selettore;

    public ControllerConfiguratore(Contesto contesto, Configuratore utente) {
        super(contesto);
        this.utente = utente;
        this.vista = new VistaConfiguratore(console);
        this.editor = new EditorCorpoDati(contesto);
        this.selettore = new SelettoreGiorni(console);
    }

    public void avvia() {
        if (!servizi.sistema().configurato() && !new ControllerConfigurazioneIniziale(contesto).avvia()) {
            return;
        }
        cruscotto();
        cicloMenu(this::menu);
    }

    private CicloMensile ciclo() {
        return servizi.sistema().ciclo();
    }

    private CorpoDati corpoDati() {
        return servizi.sistema().corpoDati();
    }

    private void cruscotto() {
        CicloMensile ciclo = ciclo();
        Map<StatoVisita, Long> piano = servizi.sistema().archivio().nelMese(ciclo.mesePiano()).stream()
                .collect(Collectors.groupingBy(Visita::stato, () -> new EnumMap<>(StatoVisita.class), Collectors.counting()));
        vista.cruscotto(new Cruscotto(servizi.ciclo().oggi(), ciclo,
                corpoDati().luoghiAttivi().size(),
                corpoDati().tipiAttivi().size(),
                servizi.sistema().utenti().volontariAttivi().size(),
                servizi.sistema().utenti().fruitori().size(),
                piano));
    }

    private Menu menu() {
        CicloMensile ciclo = ciclo();
        Menu menu = new Menu(t("menu.configuratore.titolo", utente.username(), ciclo.fase()), t("menu.logout"));
        menu.gruppo(t("menu.gruppo.consulta"))
                .voce(t("menu.cfg.stato"), this::cruscotto)
                .voce(t("menu.cfg.luoghi_tipi"), this::luoghiETipi)
                .voce(t("menu.cfg.volontari"), this::volontari)
                .voce(t("menu.cfg.visite"), this::visitePerStato);
        menu.gruppo(t("menu.gruppo.ciclo"));
        switch (ciclo.fase()) {
            case RACCOLTA_DISPONIBILITA -> menu.voceEvidenziata(
                    t("menu.cfg.chiudi_disponibilita", ciclo.meseDisponibilita()), t("menu.cfg.fase_successiva"),
                    this::chiudiRaccoltaDisponibilita);
            case GENERAZIONE_PIANO -> menu.voceEvidenziata(
                    t("menu.cfg.genera_piano", ciclo.mesePiano()), t("menu.cfg.fase_successiva"), this::generaPiano);
            case MODIFICA_CORPO_DATI -> menu
                    .voce(t("menu.cfg.modifica_corpo_dati"), t("menu.cfg.modifica_corpo_dati_nota"), this::modificaCorpoDati)
                    .voceEvidenziata(t("menu.cfg.apri_iscrizioni", ciclo.mesePiano()), t("menu.cfg.fase_successiva"),
                            this::apriRaccoltaIscrizioni);
            case RACCOLTA_ISCRIZIONI -> menu.voceEvidenziata(
                    t("menu.cfg.chiudi_iscrizioni", ciclo.mesePiano()), t("menu.cfg.fase_successiva"),
                    this::chiudiRaccoltaIscrizioni);
        }
        menu.gruppo(t("menu.gruppo.calendario"))
                .voce(t("menu.cfg.date_precluse", ciclo.meseDatePrecluse()),
                        msg("menu.cfg.date_precluse_nota", servizi.ciclo().datePrecluse().size()), this::datePrecluse)
                .voce(t("menu.cfg.max_persone"),
                        t("menu.cfg.max_persone_nota", servizi.sistema().parametri().maxPersonePerIscrizione()),
                        this::maxPersone);
        menu.gruppo(t("menu.gruppo.account"))
                .voce(t("menu.cfg.nuovo_configuratore"), this::nuovoConfiguratore)
                .voce(t("menu.cambia_password"), () -> cambiaPassword(utente))
                .voce(t("menu.lingua"), this::cambiaLingua);
        return menu;
    }

    private String msg(String chiave, int n) {
        return console.msg().plurale(chiave, n);
    }

    // ------------------------------------------------------------------ consultazione

    private void luoghiETipi() {
        vista.luoghiETipi(corpoDati().luoghiAttivi(), corpoDati()::tipiAttiviDi, corpoDati().tipiAttivi());
    }

    private void volontari() {
        YearMonth mese = servizi.disponibilita().mese();
        vista.volontari(servizi.sistema().utenti().volontariAttivi(), corpoDati()::tipiAttiviDi, mese,
                v -> servizi.disponibilita().disponibilita(v).size());
    }

    private void visitePerStato() {
        Map<StatoVisita, Integer> conteggi = new EnumMap<>(StatoVisita.class);
        for (StatoVisita stato : StatoVisita.values()) {
            conteggi.put(stato, servizi.sistema().archivio().conStato(stato).size());
        }
        vista.scegliStato(conteggi).ifPresent(stato ->
                vista.visiteNelloStato(stato, servizi.sistema().archivio().conStato(stato)));
    }

    // ------------------------------------------------------------------ calendario e parametri

    private void datePrecluse() {
        YearMonth mese = servizi.ciclo().meseDatePrecluse();
        SortedSet<LocalDate> giorni = new TreeSet<>();
        for (int g = 1; g <= mese.lengthOfMonth(); g++) {
            giorni.add(mese.atDay(g));
        }
        SortedSet<LocalDate> scelte = selettore.seleziona(new SelettoreGiorni.Richiesta(mese, giorni, Set.of(),
                servizi.ciclo().datePrecluse(), t("date_precluse.titolo", mese), t("date_precluse.legenda")));
        servizi.ciclo().impostaDatePrecluse(scelte);
        vista.datePrecluseSalvate(mese, scelte.size());
    }

    private void maxPersone() {
        int attuale = servizi.sistema().parametri().maxPersonePerIscrizione();
        console.sezione(t("parametri.titolo"));
        vista.nota("parametri.spiegazione");
        var nuovo = console.chiediInteroFacoltativo(t("parametri.domanda", attuale, ParametriSistema.LIMITE_MAX_PERSONE),
                1, ParametriSistema.LIMITE_MAX_PERSONE);
        if (nuovo.isEmpty() || nuovo.getAsInt() == attuale) {
            vista.nota("parametri.invariato");
            return;
        }
        servizi.ciclo().impostaMaxPersone(nuovo.getAsInt());
        vista.successo("parametri.salvato", nuovo.getAsInt());
    }

    // ------------------------------------------------------------------ ciclo mensile

    private void chiudiRaccoltaDisponibilita() {
        YearMonth mese = ciclo().meseDisponibilita();
        long volontari = servizi.sistema().utenti().volontariAttivi().stream()
                .filter(v -> !servizi.disponibilita().disponibilita(v).isEmpty())
                .count();
        vista.info("ciclo.disponibilita_raccolte", volontari, servizi.sistema().utenti().volontariAttivi().size(), mese);
        if (!vista.conferma("ciclo.chiudi_disponibilita.conferma", mese)) {
            return;
        }
        servizi.ciclo().chiudiRaccoltaDisponibilita();
        vista.successo("ciclo.chiudi_disponibilita.fatto", mese);
        cruscotto();
    }

    private void generaPiano() {
        YearMonth mese = ciclo().mesePiano();
        if (!vista.conferma("ciclo.genera_piano.conferma", mese)) {
            return;
        }
        List<Visita> visite = servizi.ciclo().generaPiano();
        vista.pianoGenerato(mese, visite);
        cruscotto();
    }

    private void apriRaccoltaIscrizioni() {
        YearMonth mese = ciclo().mesePiano();
        if (!vista.conferma("ciclo.apri_iscrizioni.conferma", mese)) {
            return;
        }
        servizi.ciclo().apriRaccoltaIscrizioni();
        vista.successo("ciclo.apri_iscrizioni.fatto", mese);
        cruscotto();
    }

    private void chiudiRaccoltaIscrizioni() {
        YearMonth mese = ciclo().mesePiano();
        if (!vista.conferma("ciclo.chiudi_iscrizioni.conferma", mese)) {
            return;
        }
        EsitoChiusura esito = servizi.ciclo().chiudiRaccoltaIscrizioni();
        vista.esitoChiusura(esito);
        cruscotto();
    }

    // ------------------------------------------------------------------ modifica del corpo dati

    private void modificaCorpoDati() {
        cicloMenu(this::menuModifica, () -> ciclo().fase() == FaseCiclo.MODIFICA_CORPO_DATI);
    }

    private Menu menuModifica() {
        return new Menu(t("menu.modifica.titolo"), t("menu.indietro"))
                .gruppo(t("menu.gruppo.aggiungi"))
                .voce(t("menu.modifica.nuovo_luogo"), this::nuovoLuogo)
                .voce(t("menu.modifica.nuovo_tipo"), this::nuovoTipo)
                .voce(t("menu.modifica.associa_volontario"), this::associaVolontario)
                .gruppo(t("menu.gruppo.rimuovi"))
                .voce(t("menu.modifica.rimuovi_luogo"), this::rimuoviLuogo)
                .voce(t("menu.modifica.rimuovi_tipo"), this::rimuoviTipo)
                .voce(t("menu.modifica.rimuovi_volontario"), this::rimuoviVolontario);
    }

    private void nuovoLuogo() {
        BozzaCorpoDati bozza = servizi.corpoDati().nuovaModifica();
        editor.nuovoLuogo(bozza);
        salva(bozza);
    }

    private void nuovoTipo() {
        Optional<Luogo> luogo = scegli(t("modifica.scegli_luogo"), corpoDati().luoghiAttivi(), Luogo::nome, "luoghi.nessuno");
        if (luogo.isPresent()) {
            BozzaCorpoDati bozza = servizi.corpoDati().nuovaModifica();
            editor.nuovoTipo(bozza, luogo.get());
            salva(bozza);
        }
    }

    private void associaVolontario() {
        Optional<TipoVisita> tipo = scegli(t("modifica.scegli_tipo"), corpoDati().tipiAttivi(), this::descrivi, "tipi.nessuno");
        if (tipo.isPresent()) {
            BozzaCorpoDati bozza = servizi.corpoDati().nuovaModifica();
            editor.associaVolontari(bozza, tipo.get());
            salva(bozza);
        }
    }

    private void salva(BozzaCorpoDati bozza) {
        editor.vista().riepilogo(bozza, Optional.empty());
        if (!vista.conferma("modifica.salvare")) {
            vista.nota("modifica.non_salvata");
            return;
        }
        servizi.corpoDati().confermaModifica(bozza);
        vista.successo("modifica.salvata");
    }

    private void rimuoviLuogo() {
        scegli(t("modifica.rimuovi_luogo"), corpoDati().luoghiAttivi(), Luogo::nome, "luoghi.nessuno")
                .ifPresent(l -> rimuovi(servizi.corpoDati().effettiRimozione(l)));
    }

    private void rimuoviTipo() {
        scegli(t("modifica.rimuovi_tipo"), corpoDati().tipiAttivi(), this::descrivi, "tipi.nessuno")
                .ifPresent(tv -> rimuovi(servizi.corpoDati().effettiRimozione(tv)));
    }

    private void rimuoviVolontario() {
        Function<Volontario, String> etichetta = v -> v.username() + "  " + console.stile().attenuato(
                corpoDati().tipiAttiviDi(v).stream().map(TipoVisita::titolo).collect(Collectors.joining(", ")));
        scegli(t("modifica.rimuovi_volontario"), servizi.sistema().utenti().volontariAttivi(), etichetta, "volontari.nessuno")
                .ifPresent(v -> rimuovi(servizi.corpoDati().effettiRimozione(v)));
    }

    private void rimuovi(EffettiRimozione effetti) {
        vista.anteprimaRimozione(effetti);
        if (!vista.conferma("rimozione.conferma")) {
            vista.nota("modifica.non_salvata");
            return;
        }
        servizi.corpoDati().rimuovi(effetti);
        vista.successo("rimozione.fatta");
    }

    private String descrivi(TipoVisita tipo) {
        return tipo.titolo() + "  " + console.stile().attenuato(tipo.luogo().nome());
    }

    // ------------------------------------------------------------------ account

    private void nuovoConfiguratore() {
        console.sezione(t("configuratore.nuovo.titolo"));
        vista.nota("configuratore.nuovo.spiegazione");
        vista.nota("input.suggerimento_annulla");
        Configuratore nuovo = riprova(() -> servizi.accesso().creaConfiguratore(
                console.chiediTesto(t("accesso.username")),
                console.chiediTesto(t("configuratore.nuovo.password"))));
        vista.successo("configuratore.nuovo.fatto", nuovo.username());
    }
}
