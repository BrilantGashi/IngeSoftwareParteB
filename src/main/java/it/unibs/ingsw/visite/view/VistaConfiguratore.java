package it.unibs.ingsw.visite.view;

import it.unibs.ingsw.visite.model.CicloMensile;
import it.unibs.ingsw.visite.model.EffettiRimozione;
import it.unibs.ingsw.visite.model.FaseCiclo;
import it.unibs.ingsw.visite.model.Luogo;
import it.unibs.ingsw.visite.model.StatoVisita;
import it.unibs.ingsw.visite.model.TipoVisita;
import it.unibs.ingsw.visite.model.Visita;
import it.unibs.ingsw.visite.model.Volontario;
import it.unibs.ingsw.visite.service.ServizioCiclo.EsitoChiusura;
import it.unibs.ingsw.visite.view.console.Console;
import it.unibs.ingsw.visite.view.console.Tabella;
import it.unibs.ingsw.visite.view.console.Testo;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Schermate del configuratore: cruscotto, elenchi del corpo dati, visite e ciclo mensile. */
public final class VistaConfiguratore extends VistaBase {

    /** Dati mostrati nel cruscotto. */
    public record Cruscotto(LocalDate oggi,
                            CicloMensile ciclo,
                            int luoghi,
                            int tipi,
                            int volontari,
                            int fruitori,
                            Map<StatoVisita, Long> visitePiano) {
    }

    public VistaConfiguratore(Console console) {
        super(console);
    }

    public void cruscotto(Cruscotto c) {
        CicloMensile ciclo = c.ciclo();
        List<Map.Entry<String, String>> righe = new ArrayList<>();
        righe.add(Map.entry(t("cruscotto.oggi"), Testo.maiuscolaIniziale(msg().dataLunga(c.oggi()))));
        righe.add(Map.entry(t("cruscotto.fase"), etichetta(ciclo.fase())));
        righe.add(Map.entry("", stile().attenuato(descrizioneFase(ciclo))));
        righe.add(Map.entry(t("cruscotto.ciclo"), sequenzaFasi(ciclo.fase())));
        righe.add(Map.entry(t("cruscotto.piano"), msg().mese(ciclo.mesePiano()) + riepilogoPiano(c.visitePiano())));
        righe.add(Map.entry(t("cruscotto.disponibilita"), msg().mese(ciclo.meseDisponibilita())));
        righe.add(Map.entry(t("cruscotto.date_precluse"), msg().mese(ciclo.meseDatePrecluse())));
        righe.add(Map.entry(t("cruscotto.corpo_dati"), String.join(" · ",
                Testo.indivisibile(msg().plurale("conteggio.luoghi", c.luoghi())),
                Testo.indivisibile(msg().plurale("conteggio.tipi", c.tipi())),
                Testo.indivisibile(msg().plurale("conteggio.volontari", c.volontari())),
                Testo.indivisibile(msg().plurale("conteggio.fruitori", c.fruitori())))));
        console.riga();
        console.riquadro(t("cruscotto.titolo"), console.righeProprieta(righe, console.larghezzaUtile() - 4));
    }

    private String descrizioneFase(CicloMensile ciclo) {
        return switch (ciclo.fase()) {
            case RACCOLTA_DISPONIBILITA -> t("fase.descrizione.raccolta_disponibilita", ciclo.meseDisponibilita());
            case GENERAZIONE_PIANO -> t("fase.descrizione.generazione_piano", ciclo.mesePiano());
            case MODIFICA_CORPO_DATI -> t("fase.descrizione.modifica_corpo_dati");
            case RACCOLTA_ISCRIZIONI -> t("fase.descrizione.raccolta_iscrizioni", ciclo.mesePiano());
        };
    }

    private String sequenzaFasi(FaseCiclo attuale) {
        return Arrays.stream(FaseCiclo.values()).map(f -> {
            String nome = Testo.indivisibile(t("fase.breve." + f.name().toLowerCase(Locale.ROOT)));
            if (f == attuale) {
                return stile().gialloGrassetto(Testo.indivisibile(console.simboli().corrente() + " " + nome));
            }
            if (f.ordinal() < attuale.ordinal()) {
                return stile().verde(Testo.indivisibile(console.simboli().spunta() + " " + nome));
            }
            return stile().grigio(Testo.indivisibile(console.simboli().punto() + " " + nome));
        }).collect(Collectors.joining("  "));
    }

    private String riepilogoPiano(Map<StatoVisita, Long> visite) {
        long totale = visite.values().stream().mapToLong(Long::longValue).sum();
        if (totale == 0) {
            return stile().attenuato(" · " + t("cruscotto.piano_vuoto"));
        }
        String dettaglio = Arrays.stream(StatoVisita.values())
                .filter(s -> visite.getOrDefault(s, 0L) > 0)
                .map(s -> msg().plurale("conteggio.stato." + s.name().toLowerCase(Locale.ROOT), visite.get(s)))
                .collect(Collectors.joining(", "));
        return " · " + msg().plurale("conteggio.visite", totale) + stile().attenuato(" (" + dettaglio + ")");
    }

    // ------------------------------------------------------------------ etichette per gli elenchi di scelta

    /** "Titolo · luogo", per scegliere un tipo di visita. */
    public String descrivi(TipoVisita tipo) {
        return tipo.titolo() + stile().attenuato(" · " + tipo.luogo().nome());
    }

    /** "username · tipi di visita che guida", per scegliere un volontario. */
    public String descrivi(Volontario volontario, List<TipoVisita> tipi) {
        return volontario.username() + stile().attenuato(" · "
                + tipi.stream().map(TipoVisita::titolo).collect(Collectors.joining(", ")));
    }

    // ------------------------------------------------------------------ consultazione

    public void luoghiETipi(List<Luogo> luoghi, List<TipoVisita> tipi) {
        console.sezione(t("consulta.luoghi_tipi.titolo"));
        if (luoghi.isEmpty()) {
            nota("luoghi.nessuno");
            return;
        }
        nota("consulta.luoghi_tipi.totale", msg().plurale("conteggio.luoghi", luoghi.size()),
                msg().plurale("conteggio.tipi", tipi.size()));
        tipiVisita(tipi, TipoVisita::volontariAttivi);
    }

    public void volontari(List<Volontario> volontari, Function<Volontario, List<TipoVisita>> tipiDi,
                          YearMonth meseDisponibilita, Function<Volontario, Integer> disponibilita) {
        console.sezione(t("consulta.volontari.titolo"));
        if (volontari.isEmpty()) {
            nota("volontari.nessuno");
            return;
        }
        Tabella tabella = new Tabella()
                .colonna(t("col.volontario"))
                .colonnaTesto(t("col.tipi_visita"))
                .colonnaNumerica(t("col.disponibilita_mese", meseDisponibilita));
        for (Volontario v : volontari) {
            String tipi = tipiDi.apply(v).stream().map(TipoVisita::titolo).collect(Collectors.joining(", "));
            int giorni = disponibilita.apply(v);
            tabella.riga(v.username(), tipi.isEmpty() ? stile().attenuato("-") : tipi,
                    giorni == 0 ? stile().attenuato("0") : Integer.toString(giorni));
        }
        console.tabella(tabella);
    }

    /** Chiede di quale stato mostrare le visite, indicando quante ce ne sono per ciascuno. */
    public Optional<StatoVisita> scegliStato(Map<StatoVisita, Integer> conteggi) {
        console.sezione(t("consulta.visite.titolo"));
        List<StatoVisita> stati = Arrays.asList(StatoVisita.values());
        return console.scegli(t("input.numero"), stati,
                s -> etichetta(s) + "  " + stile().attenuato("(" + conteggi.getOrDefault(s, 0) + ")"));
    }

    public void visiteNelloStato(StatoVisita stato, List<Visita> visite) {
        console.riga();
        console.scrivi(t("consulta.visite.nello_stato", etichetta(stato)));
        visite(visite, EnumSet.of(ColonnaVisite.LUOGO, ColonnaVisite.GUIDA));
    }

    // ------------------------------------------------------------------ ciclo mensile

    public void pianoGenerato(YearMonth mese, List<Visita> visite) {
        console.riga();
        if (visite.isEmpty()) {
            avviso("ciclo.piano_vuoto", mese);
            return;
        }
        successo("ciclo.piano_generato", msg().plurale("conteggio.visite", visite.size()), mese);
        visite(visite, EnumSet.of(ColonnaVisite.LUOGO, ColonnaVisite.GUIDA));
    }

    public void esitoChiusura(EsitoChiusura esito) {
        successo("ciclo.iscrizioni_chiuse", esito.confermate(), esito.cancellate());
    }

    public void datePrecluseSalvate(YearMonth mese, int quante) {
        successo("date_precluse.salvate", msg().plurale("conteggio.date", quante), mese);
    }

    // ------------------------------------------------------------------ rimozioni

    public void anteprimaRimozione(EffettiRimozione effetti) {
        console.riga();
        console.scrivi(stile().gialloGrassetto(t("rimozione.anteprima")));
        List<String> voci = new ArrayList<>();
        effetti.luoghiOrdinati().forEach(l -> voci.add(t("rimozione.luogo", l.nome())));
        effetti.tipiOrdinati().forEach(tv -> voci.add(t("rimozione.tipo", tv.titolo(), tv.luogo().nome())));
        effetti.volontariOrdinati().forEach(v -> voci.add(t("rimozione.volontario", v.username())));
        console.elenco(voci);
        nota("rimozione.nota");
    }
}
