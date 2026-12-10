package it.unibs.ingsw.visite.controller;

import it.unibs.ingsw.visite.model.Fruitore;
import it.unibs.ingsw.visite.model.Iscrizione;
import it.unibs.ingsw.visite.model.Visita;
import it.unibs.ingsw.visite.service.ServizioIscrizioni;
import it.unibs.ingsw.visite.view.VistaFruitore;
import it.unibs.ingsw.visite.view.console.Menu;

import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

/** Casi d'uso del fruitore: programma delle visite, iscrizione e disdetta. */
public final class ControllerFruitore extends ControllerBase {

    private final Fruitore utente;
    private final VistaFruitore vista;

    public ControllerFruitore(Contesto contesto, Fruitore utente) {
        super(contesto);
        this.utente = utente;
        this.vista = new VistaFruitore(console);
    }

    private ServizioIscrizioni iscrizioni() {
        return servizi.iscrizioni();
    }

    public void avvia() {
        if (iscrizioni().raccoltaAperta()) {
            vista.info("fruitore.raccolta_aperta", iscrizioni().mesePiano(),
                    console.msg().plurale("conteggio.visite", iscrizioni().visitePrenotabili(utente).size()));
        }
        cicloMenu(this::menu);
    }

    private Menu menu() {
        Menu menu = new Menu(t("menu.fruitore.titolo", utente.username()), t("menu.logout"));
        if (iscrizioni().raccoltaAperta()) {
            menu.voceEvidenziata(t("menu.fru.iscriviti"), t("menu.fru.iscriviti_nota", iscrizioni().mesePiano()),
                    this::iscriviti);
        } else {
            menu.voce(t("menu.fru.iscriviti"), t("menu.fru.raccolta_chiusa"), this::iscriviti);
        }
        int attive = iscrizioni().iscrizioniDisdicibili(utente).size();
        return menu
                .voce(t("menu.fru.programma"), this::programma)
                .voce(t("menu.fru.iscrizioni"), console.msg().plurale("menu.fru.iscrizioni_nota", iscrizioni().iscrizioniDi(utente).size()),
                        this::mieIscrizioni)
                .voce(t("menu.fru.disdici"), attive == 0 ? null : console.msg().plurale("menu.fru.disdici_nota", attive),
                        this::disdici)
                .gruppo(t("menu.gruppo.account"))
                .voce(t("menu.cambia_password"), () -> cambiaPassword(utente))
                .voce(t("menu.lingua"), this::cambiaLingua);
    }

    private void programma() {
        vista.programma(iscrizioni().visiteInProgramma());
    }

    private void iscriviti() {
        if (!iscrizioni().raccoltaAperta()) {
            vista.raccoltaChiusa();
            return;
        }
        YearMonth mese = iscrizioni().mesePiano();
        List<Visita> prenotabili = iscrizioni().visitePrenotabili(utente);
        if (prenotabili.isEmpty()) {
            vista.nessunaVisitaPrenotabile(mese);
            return;
        }
        Optional<Visita> scelta = vista.scegliVisitaDaPrenotare(mese, prenotabili);
        if (scelta.isEmpty()) {
            return;
        }
        Visita visita = scelta.get();
        vista.dettaglio(visita);
        int massimo = Math.min(iscrizioni().maxPersonePerIscrizione(), visita.postiLiberi());
        int persone = vista.chiediPersone(massimo);
        if (!vista.conferma("fruitore.prenota.conferma", console.msg().plurale("conteggio.persone", persone),
                visita.tipo().titolo(), visita.data())) {
            vista.operazioneAnnullata();
            return;
        }
        Iscrizione iscrizione = iscrizioni().iscrivi(utente, visita, persone);
        vista.iscrizioneConfermata(iscrizione);
    }

    private void mieIscrizioni() {
        vista.iscrizioni(iscrizioni().iscrizioniDi(utente));
    }

    private void disdici() {
        Optional<Iscrizione> scelta = vista.scegliIscrizioneDaDisdire(iscrizioni().iscrizioniDisdicibili(utente));
        if (scelta.isEmpty()) {
            return;
        }
        Iscrizione iscrizione = scelta.get();
        if (!vista.conferma("fruitore.disdici.conferma", iscrizione.codice(), iscrizione.visita().tipo().titolo())) {
            vista.operazioneAnnullata();
            return;
        }
        iscrizioni().disdici(utente, iscrizione);
        vista.disdettaEffettuata(iscrizione);
    }
}
