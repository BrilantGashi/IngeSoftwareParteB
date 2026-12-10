package it.unibs.ingsw.visite.view;

import it.unibs.ingsw.visite.i18n.Messaggi;
import it.unibs.ingsw.visite.model.FaseCiclo;
import it.unibs.ingsw.visite.model.Localizzabile;
import it.unibs.ingsw.visite.model.StatoVisita;
import it.unibs.ingsw.visite.model.TipoVisita;
import it.unibs.ingsw.visite.model.Visita;
import it.unibs.ingsw.visite.model.Volontario;
import it.unibs.ingsw.visite.view.console.Console;
import it.unibs.ingsw.visite.view.console.Stile;
import it.unibs.ingsw.visite.view.console.Tabella;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Base delle View: accesso alla {@link Console} e alle traduzioni, più la presentazione degli
 * elementi del dominio condivisa tra i ruoli (tabelle di visite e tipi di visita, etichette di stato).
 * Le View mostrano dati e raccolgono input, ma non prendono decisioni: quelle spettano ai controller.
 */
public abstract class VistaBase {

    protected final Console console;

    protected VistaBase(Console console) {
        this.console = Objects.requireNonNull(console, "console");
    }

    protected Messaggi msg() {
        return console.msg();
    }

    protected Stile stile() {
        return console.stile();
    }

    protected String t(String chiave, Object... argomenti) {
        return console.msg().t(chiave, argomenti);
    }

    // ------------------------------------------------------------------ messaggi

    public void successo(String chiave, Object... argomenti) {
        console.successo(t(chiave, argomenti));
    }

    public void avviso(String chiave, Object... argomenti) {
        console.avviso(t(chiave, argomenti));
    }

    public void info(String chiave, Object... argomenti) {
        console.info(t(chiave, argomenti));
    }

    public void nota(String chiave, Object... argomenti) {
        console.nota(t(chiave, argomenti));
    }

    public void errore(Localizzabile errore) {
        console.errore(msg().t(errore));
    }

    public void erroreInatteso(Throwable e) {
        console.errore(t("err.inatteso", e.getClass().getSimpleName() + ": " + e.getMessage()));
    }

    public void operazioneAnnullata() {
        console.avviso(t("msg.annullato"));
    }

    public boolean conferma(String chiave, Object... argomenti) {
        return console.chiediConferma(t(chiave, argomenti));
    }

    // ------------------------------------------------------------------ elementi del dominio

    public String etichetta(StatoVisita stato) {
        String testo = t(stato.chiave());
        return switch (stato) {
            case PROPOSTA -> stile().cianoGrassetto(testo);
            case COMPLETA -> stile().magentaGrassetto(testo);
            case CONFERMATA -> stile().verdeGrassetto(testo);
            case CANCELLATA -> stile().rossoGrassetto(testo);
            case EFFETTUATA -> stile().grigio(testo);
        };
    }

    public String etichetta(FaseCiclo fase) {
        return stile().gialloGrassetto(t(fase.chiave()));
    }

    protected String orario(TipoVisita tipo) {
        return msg().ora(tipo.oraInizio()) + "–" + msg().ora(tipo.oraFine());
    }

    protected String partecipanti(TipoVisita tipo) {
        return tipo.minPartecipanti() + "–" + tipo.maxPartecipanti();
    }

    protected static String volontari(List<Volontario> volontari) {
        return volontari.stream().map(Volontario::username).collect(Collectors.joining(", "));
    }

    /** Tabella delle visite; con {@code numerata} aggiunge una colonna "#" per sceglierne una. */
    protected Tabella tabellaVisite(List<Visita> visite, boolean conGuida, boolean numerata) {
        Tabella tabella = new Tabella();
        if (numerata) {
            tabella.colonnaNumerica("#");
        }
        tabella.colonna(t("col.data")).colonna(t("col.orario"))
                .colonnaComprimibile(t("col.visita")).colonnaComprimibile(t("col.luogo"));
        if (conGuida) {
            tabella.colonna(t("col.guida"));
        }
        tabella.colonna(t("col.stato")).colonnaNumerica(t("col.posti"));
        int n = 0;
        for (Visita v : visite) {
            List<String> celle = new java.util.ArrayList<>();
            if (numerata) {
                celle.add(Integer.toString(++n));
            }
            celle.add(msg().data(v.data()));
            celle.add(orario(v.tipo()));
            celle.add(v.tipo().titolo());
            celle.add(v.luogo().nome());
            if (conGuida) {
                celle.add(v.guida().username());
            }
            celle.add(etichetta(v.stato()));
            celle.add(v.iscritti() + "/" + v.tipo().maxPartecipanti());
            tabella.riga(celle);
        }
        return tabella;
    }

    public void visite(List<Visita> visite, boolean conGuida) {
        if (visite.isEmpty()) {
            nota("visite.nessuna");
            return;
        }
        console.tabella(tabellaVisite(visite, conGuida, false));
    }

    /** Mostra le visite numerate e chiede quale scegliere (0 per annullare). */
    public Optional<Visita> scegliVisita(List<Visita> visite, boolean conGuida) {
        if (visite.isEmpty()) {
            return Optional.empty();
        }
        console.tabella(tabellaVisite(visite, conGuida, true));
        int scelta = console.chiediIntero(t("input.numero_o_zero"), 0, visite.size());
        return scelta == 0 ? Optional.empty() : Optional.of(visite.get(scelta - 1));
    }

    public void tipiVisita(List<TipoVisita> tipi, boolean conVolontari) {
        tipiVisita(tipi, conVolontari ? TipoVisita::volontariAttivi : null);
    }

    /** @param volontariDi volontari da mostrare per ogni tipo, oppure {@code null} per non mostrarli */
    public void tipiVisita(List<TipoVisita> tipi, java.util.function.Function<TipoVisita, List<Volontario>> volontariDi) {
        boolean conVolontari = volontariDi != null;
        if (tipi.isEmpty()) {
            nota("tipi.nessuno");
            return;
        }
        Tabella tabella = new Tabella()
                .colonnaComprimibile(t("col.tipo_visita"))
                .colonnaComprimibile(t("col.luogo"))
                .colonna(t("col.giorni"))
                .colonna(t("col.orario"))
                .colonna(t("col.periodo"))
                .colonnaNumerica(t("col.partecipanti"))
                .colonna(t("col.biglietto"));
        if (conVolontari) {
            tabella.colonnaComprimibile(t("col.volontari"));
        }
        for (TipoVisita tipo : tipi) {
            List<String> celle = new java.util.ArrayList<>(List.of(
                    tipo.titolo(),
                    tipo.luogo().nome(),
                    msg().giorni(tipo.giorni()),
                    orario(tipo),
                    msg().periodo(tipo.periodo()),
                    partecipanti(tipo),
                    msg().siNo(tipo.bigliettoNecessario())));
            if (conVolontari) {
                celle.add(volontari(volontariDi.apply(tipo)));
            }
            tabella.riga(celle);
        }
        console.tabella(tabella);
    }
}
