package it.unibs.ingsw.visite.view;

import it.unibs.ingsw.visite.i18n.Messaggi;
import it.unibs.ingsw.visite.model.FaseCiclo;
import it.unibs.ingsw.visite.model.Localizzabile;
import it.unibs.ingsw.visite.model.Luogo;
import it.unibs.ingsw.visite.model.StatoVisita;
import it.unibs.ingsw.visite.model.TipoVisita;
import it.unibs.ingsw.visite.model.Visita;
import it.unibs.ingsw.visite.model.Volontario;
import it.unibs.ingsw.visite.view.console.Console;
import it.unibs.ingsw.visite.view.console.Stile;
import it.unibs.ingsw.visite.view.console.Tabella;
import it.unibs.ingsw.visite.view.console.Testo;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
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

    /** Colonne facoltative della tabella delle visite. */
    protected enum ColonnaVisite {
        /** Numero progressivo, per sceglierne una. */
        NUMERO,
        LUOGO,
        GUIDA,
        STATO
    }

    /** Ordine cronologico in cui le visite vengono mostrate (e numerate). */
    protected static final Comparator<Visita> CRONOLOGICO = Comparator.comparing(Visita::data)
            .thenComparing(v -> v.tipo().oraInizio())
            .thenComparing(v -> v.tipo().titolo(), String.CASE_INSENSITIVE_ORDER);

    /** Agenda delle visite: una riga di gruppo per ogni giorno, poi le visite di quel giorno. */
    protected Tabella tabellaVisite(List<Visita> visite, Set<ColonnaVisite> colonne) {
        Tabella tabella = new Tabella();
        if (colonne.contains(ColonnaVisite.NUMERO)) {
            tabella.colonnaNumerica("#");
        }
        tabella.colonna(t("col.orario")).colonnaTesto(t("col.visita"));
        if (colonne.contains(ColonnaVisite.LUOGO)) {
            tabella.colonnaTesto(t("col.luogo"));
        }
        if (colonne.contains(ColonnaVisite.GUIDA)) {
            tabella.colonna(t("col.guida"));
        }
        if (colonne.contains(ColonnaVisite.STATO)) {
            tabella.colonna(t("col.stato"));
        }
        tabella.colonnaNumerica(t("col.posti"));
        int n = 0;
        LocalDate giorno = null;
        for (Visita v : visite) {
            if (!v.data().equals(giorno)) {
                giorno = v.data();
                tabella.gruppo(stile().grassetto(Testo.maiuscolaIniziale(msg().dataLunga(giorno))));
            }
            List<String> celle = new ArrayList<>();
            if (colonne.contains(ColonnaVisite.NUMERO)) {
                celle.add(Integer.toString(++n));
            }
            celle.add(orario(v.tipo()));
            celle.add(v.tipo().titolo());
            if (colonne.contains(ColonnaVisite.LUOGO)) {
                celle.add(v.luogo().nome());
            }
            if (colonne.contains(ColonnaVisite.GUIDA)) {
                celle.add(v.guida().username());
            }
            if (colonne.contains(ColonnaVisite.STATO)) {
                celle.add(etichetta(v.stato()));
            }
            celle.add(v.iscritti() + "/" + v.tipo().maxPartecipanti());
            tabella.riga(celle);
        }
        return tabella;
    }

    protected void visite(List<Visita> visite, Set<ColonnaVisite> colonne) {
        if (visite.isEmpty()) {
            nota("visite.nessuna");
            return;
        }
        console.tabella(tabellaVisite(visite.stream().sorted(CRONOLOGICO).toList(), colonne));
    }

    /** Mostra le visite numerate e chiede quale scegliere (0 per annullare). */
    protected Optional<Visita> scegliVisita(List<Visita> visite, Set<ColonnaVisite> colonne) {
        if (visite.isEmpty()) {
            return Optional.empty();
        }
        List<Visita> ordinate = visite.stream().sorted(CRONOLOGICO).toList();
        EnumSet<ColonnaVisite> conNumero = EnumSet.of(ColonnaVisite.NUMERO);
        conNumero.addAll(colonne);
        console.tabella(tabellaVisite(ordinate, conNumero));
        int scelta = console.chiediIntero(t("input.numero_o_zero"), 0, ordinate.size());
        return scelta == 0 ? Optional.empty() : Optional.of(ordinate.get(scelta - 1));
    }

    /** Nome del luogo seguito dall'indirizzo, attenuato. */
    protected String luogoConIndirizzo(Luogo luogo) {
        return stile().grassetto(luogo.nome()) + stile().attenuato(" · " + luogo.indirizzo().formatta());
    }

    /**
     * Tabella dei tipi di visita, raggruppati per luogo.
     *
     * @param volontariDi volontari da mostrare per ogni tipo, oppure {@code null} per non mostrarli
     */
    protected void tipiVisita(List<TipoVisita> tipi, Function<TipoVisita, List<Volontario>> volontariDi) {
        if (tipi.isEmpty()) {
            nota("tipi.nessuno");
            return;
        }
        Tabella tabella = new Tabella()
                .colonnaTesto(t("col.tipo_visita"))
                .colonnaTesto(t("col.giorni"))
                .colonna(t("col.orario"))
                .colonna(t("col.periodo"))
                .colonnaNumerica(t("col.partecipanti"))
                .colonna(t("col.biglietto"));
        if (volontariDi != null) {
            tabella.colonnaTesto(t("col.volontari"));
        }
        Comparator<TipoVisita> ordine = Comparator
                .comparing((TipoVisita tipo) -> tipo.luogo().nome(), String.CASE_INSENSITIVE_ORDER)
                .thenComparing(TipoVisita::titolo, String.CASE_INSENSITIVE_ORDER);
        Luogo luogo = null;
        for (TipoVisita tipo : tipi.stream().sorted(ordine).toList()) {
            if (tipo.luogo() != luogo) {
                luogo = tipo.luogo();
                tabella.gruppo(luogoConIndirizzo(luogo));
            }
            List<String> celle = new ArrayList<>(List.of(
                    tipo.titolo(),
                    msg().giorni(tipo.giorni()),
                    orario(tipo),
                    msg().periodo(tipo.periodo()),
                    partecipanti(tipo),
                    msg().siNo(tipo.bigliettoNecessario())));
            if (volontariDi != null) {
                List<Volontario> volontari = volontariDi.apply(tipo);
                celle.add(volontari.isEmpty() ? stile().attenuato("-") : volontari(volontari));
            }
            tabella.riga(celle);
        }
        console.tabella(tabella);
    }
}
