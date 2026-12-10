package it.unibs.ingsw.visite.controller;

import it.unibs.ingsw.visite.i18n.Lingua;
import it.unibs.ingsw.visite.model.EccezioneDominio;
import it.unibs.ingsw.visite.model.Localizzabile;
import it.unibs.ingsw.visite.model.Utente;
import it.unibs.ingsw.visite.service.Servizi;
import it.unibs.ingsw.visite.view.VistaAccesso;
import it.unibs.ingsw.visite.view.console.Console;
import it.unibs.ingsw.visite.view.console.FineInputException;
import it.unibs.ingsw.visite.view.console.Menu;
import it.unibs.ingsw.visite.view.console.OperazioneAnnullataException;

import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Base dei controller: ciclo dei menu, gestione uniforme di annullamenti ed errori,
 * operazioni comuni a tutti gli utenti (lingua e password).
 * <p>
 * Nessun errore di una singola azione fa terminare l'applicazione: gli errori del dominio e del
 * database vengono mostrati tradotti, quelli inattesi con un messaggio generico (e lo stack trace
 * con {@code --debug}). Solo la fine dell'input ({@link FineInputException}) chiude la sessione.
 */
abstract class ControllerBase {

    protected final Contesto contesto;
    protected final Console console;
    protected final Servizi servizi;
    private final VistaAccesso vistaComune;

    protected ControllerBase(Contesto contesto) {
        this.contesto = contesto;
        this.console = contesto.console();
        this.servizi = contesto.servizi();
        this.vistaComune = new VistaAccesso(console);
    }

    protected String t(String chiave, Object... argomenti) {
        return console.msg().t(chiave, argomenti);
    }

    /** Esegue un'azione dell'utente; restituisce vero se è terminata senza errori né annullamenti. */
    protected final boolean esegui(Runnable azione) {
        try {
            azione.run();
            return true;
        } catch (OperazioneAnnullataException e) {
            vistaComune.operazioneAnnullata();
        } catch (FineInputException e) {
            throw e;
        } catch (RuntimeException e) {
            mostraErrore(e);
        }
        return false;
    }

    private void mostraErrore(RuntimeException e) {
        if (e instanceof Localizzabile localizzabile) {
            vistaComune.errore(localizzabile);
            if (contesto.debug() && e.getCause() != null) {
                e.printStackTrace();
            }
        } else {
            vistaComune.erroreInatteso(e);
            if (contesto.debug()) {
                e.printStackTrace();
            }
        }
    }

    /** Mostra il menu ed esegue le azioni scelte finché l'utente non sceglie 0. */
    protected final void cicloMenu(Supplier<Menu> menu) {
        cicloMenu(menu, () -> true);
    }

    /**
     * Come {@link #cicloMenu(Supplier)}, ma termina anche quando la condizione diventa falsa
     * (es. il ciclo mensile è passato a un'altra fase). Il menu viene ricostruito a ogni giro,
     * così riflette sempre lo stato del sistema e la lingua corrente.
     */
    protected final void cicloMenu(Supplier<Menu> menu, BooleanSupplier continua) {
        while (continua.getAsBoolean()) {
            Optional<Runnable> scelta;
            try {
                scelta = console.menu(menu.get());
            } catch (OperazioneAnnullataException e) {
                continue;
            }
            if (scelta.isEmpty()) {
                return;
            }
            esegui(scelta.get());
        }
    }

    /**
     * Ripete un modulo finché i dati inseriti non vengono accettati dal dominio: in caso di errore
     * lo mostra e lo ripropone. L'utente può sempre uscire scrivendo "annulla".
     */
    protected final <T> T riprova(Supplier<T> modulo) {
        while (true) {
            try {
                return modulo.get();
            } catch (EccezioneDominio e) {
                vistaComune.errore(e);
                vistaComune.nota("form.riprova");
            }
        }
    }

    /** Elenco numerato tra cui scegliere; vuoto se l'elenco è vuoto o l'utente sceglie 0. */
    protected final <T> Optional<T> scegli(String titolo, List<T> opzioni, Function<T, String> etichetta,
                                           String chiaveNessuno) {
        console.sezione(titolo);
        if (opzioni.isEmpty()) {
            vistaComune.nota(chiaveNessuno);
            return Optional.empty();
        }
        return console.scegli(t("input.numero"), opzioni, etichetta);
    }

    // ------------------------------------------------------------------ operazioni comuni

    protected final void cambiaLingua() {
        Lingua lingua = vistaComune.scegliLingua();
        console.msg().imposta(lingua);
        vistaComune.linguaImpostata(lingua);
    }

    /** Cambio password volontario: richiede la password attuale. */
    protected final void cambiaPassword(Utente utente) {
        String attuale = vistaComune.chiediPasswordAttuale();
        servizi.accesso().verificaPasswordAttuale(utente, attuale);
        nuovaPassword(utente);
    }

    /** Sceglie e salva una nuova password, ripetendo la richiesta se non è valida. */
    protected final void nuovaPassword(Utente utente) {
        riprova(() -> {
            servizi.accesso().cambiaPassword(utente, vistaComune.chiediNuovaPassword());
            return utente;
        });
        vistaComune.passwordCambiata();
    }
}
