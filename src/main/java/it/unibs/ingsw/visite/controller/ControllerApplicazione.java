package it.unibs.ingsw.visite.controller;

import it.unibs.ingsw.visite.model.Configuratore;
import it.unibs.ingsw.visite.model.Fruitore;
import it.unibs.ingsw.visite.model.Utente;
import it.unibs.ingsw.visite.model.Volontario;
import it.unibs.ingsw.visite.service.ScenarioDemo;
import it.unibs.ingsw.visite.service.ServizioAccesso;
import it.unibs.ingsw.visite.view.VistaAccesso;
import it.unibs.ingsw.visite.view.VistaAccesso.Credenziali;
import it.unibs.ingsw.visite.view.console.Menu;

/**
 * Controller della schermata iniziale: accesso, registrazione dei fruitori e scelta della lingua.
 * Dopo l'accesso affida la sessione al controller del ruolo dell'utente.
 */
public final class ControllerApplicazione extends ControllerBase {

    private final VistaAccesso vista;
    private final boolean demo;

    public ControllerApplicazione(Contesto contesto, boolean demo) {
        super(contesto);
        this.vista = new VistaAccesso(console);
        this.demo = demo;
    }

    /** Ciclo principale: termina quando l'utente sceglie di uscire. */
    public void avvia() {
        suggerimenti();
        cicloMenu(this::menu);
        vista.arrivederci();
    }

    private void suggerimenti() {
        if (demo) {
            vista.accountDimostrativi(ServizioAccesso.USERNAME_INIZIALE + " / " + ServizioAccesso.PASSWORD_INIZIALE,
                    servizi.sistema().utenti().volontariAttivi().stream().map(Volontario::username).toList(),
                    ScenarioDemo.FRUITORI);
            return;
        }
        boolean primoAvvio = servizi.sistema().utenti().configuratori().stream()
                .anyMatch(c -> c.username().equals(ServizioAccesso.USERNAME_INIZIALE) && c.cambioPasswordRichiesto());
        if (primoAvvio) {
            console.riga();
            vista.credenzialiIniziali(ServizioAccesso.USERNAME_INIZIALE, ServizioAccesso.PASSWORD_INIZIALE);
        }
        if (!servizi.sistema().configurato()) {
            vista.sistemaNonConfigurato();
        }
    }

    private Menu menu() {
        return new Menu(t("menu.principale.titolo"), t("menu.esci"))
                .voce(t("menu.principale.accedi"), this::accedi)
                .voce(t("menu.principale.registrati"), t("menu.principale.registrati_nota"), this::registrati)
                .voce(t("menu.lingua"), this::cambiaLingua);
    }

    private void accedi() {
        Credenziali credenziali = vista.chiediCredenziali();
        Utente utente = servizi.accesso().accedi(credenziali.username(), credenziali.password());
        if (utente.cambioPasswordRichiesto()) {
            vista.primoAccesso();
            nuovaPassword(utente);
        }
        vista.accessoRiuscito(utente);
        sessione(utente);
    }

    private void registrati() {
        Fruitore fruitore = riprova(() -> {
            Credenziali credenziali = vista.chiediRegistrazione();
            return servizi.accesso().registraFruitore(credenziali.username(), credenziali.password());
        });
        vista.registrazioneCompletata(fruitore);
        if (vista.conferma("registrazione.accedi_ora")) {
            vista.accessoRiuscito(fruitore);
            sessione(fruitore);
        }
    }

    private void sessione(Utente utente) {
        servizi.ciclo().aggiornaStatiAutomatici();
        if (utente instanceof Configuratore configuratore) {
            new ControllerConfiguratore(contesto, configuratore).avvia();
        } else if (utente instanceof Volontario volontario) {
            new ControllerVolontario(contesto, volontario).avvia();
        } else if (utente instanceof Fruitore fruitore) {
            new ControllerFruitore(contesto, fruitore).avvia();
        }
        vista.disconnesso(utente);
    }
}
