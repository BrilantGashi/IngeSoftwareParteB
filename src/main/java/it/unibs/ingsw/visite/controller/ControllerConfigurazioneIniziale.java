package it.unibs.ingsw.visite.controller;

import it.unibs.ingsw.visite.io.ImportatoreXml;
import it.unibs.ingsw.visite.model.EccezioneDominio;
import it.unibs.ingsw.visite.model.ParametriSistema;
import it.unibs.ingsw.visite.model.Validazione;
import it.unibs.ingsw.visite.service.BozzaCorpoDati;
import it.unibs.ingsw.visite.service.DatiIniziali;
import it.unibs.ingsw.visite.view.VistaConfigurazioneIniziale;
import it.unibs.ingsw.visite.view.console.Menu;
import it.unibs.ingsw.visite.view.console.OperazioneAnnullataException;

import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Primo accesso di un configuratore a un sistema vuoto: definizione dell'ambito territoriale,
 * dei parametri e del corpo dati iniziale, in modo guidato oppure importandolo da un file XML.
 */
final class ControllerConfigurazioneIniziale extends ControllerBase {

    private static final int PASSI = 4;

    private final VistaConfigurazioneIniziale vista;
    private final EditorCorpoDati editor;
    private final ImportatoreXml importatore = new ImportatoreXml();

    ControllerConfigurazioneIniziale(Contesto contesto) {
        super(contesto);
        this.vista = new VistaConfigurazioneIniziale(console);
        this.editor = new EditorCorpoDati(contesto);
    }

    /** @return vero se al termine il sistema è configurato */
    boolean avvia() {
        vista.introduzione();
        cicloMenu(this::menu, () -> !servizi.sistema().configurato());
        return servizi.sistema().configurato();
    }

    private Menu menu() {
        return new Menu(t("setup.menu.titolo"), t("menu.logout"))
                .voce(t("setup.menu.guidata"), t("setup.menu.guidata_nota"), this::configurazioneGuidata)
                .voce(t("setup.menu.importa"), t("setup.menu.importa_nota"), this::importaDaFile)
                .voce(t("setup.menu.demo"), t("setup.menu.demo_nota"), this::datiDimostrativi);
    }

    // ------------------------------------------------------------------ configurazione guidata

    private void configurazioneGuidata() {
        vista.passo(1, PASSI, t("setup.passo.ambito"));
        BozzaCorpoDati bozza = riprova(this::ambitoTerritoriale);

        vista.passo(2, PASSI, t("setup.passo.parametri"));
        int maxPersone = vista.chiediMaxPersone(ParametriSistema.LIMITE_MAX_PERSONE);

        vista.passo(3, PASSI, t("setup.passo.luoghi"));
        vista.spiegazioneLuoghi();
        do {
            try {
                editor.nuovoLuogo(bozza);
            } catch (OperazioneAnnullataException e) {
                vista.luogoScartato();
                if (bozza.nuoviLuoghi().isEmpty() && !vista.conferma("setup.riprova_luogo")) {
                    throw e;
                }
            }
        } while (bozza.nuoviLuoghi().isEmpty() || vista.conferma("setup.altro_luogo"));

        vista.passo(4, PASSI, t("setup.passo.conferma"));
        editor.vista().riepilogo(bozza, Optional.of(maxPersone));
        if (!vista.conferma("setup.salvare")) {
            throw new OperazioneAnnullataException();
        }
        servizi.corpoDati().confermaConfigurazione(bozza, new ParametriSistema(maxPersone));
        vista.configurazioneCompletata(servizi.sistema().ciclo());
    }

    private BozzaCorpoDati ambitoTerritoriale() {
        String provincia = vista.chiediProvincia();
        List<DatiIniziali.Comune> comuni = new ArrayList<>();
        do {
            String nome = editor.vista().chiediComune();
            if (comuni.stream().anyMatch(c -> Validazione.stessoNome(c.nome(), nome))) {
                vista.comuneDuplicato(nome);
                continue;
            }
            comuni.add(new DatiIniziali.Comune(nome, editor.vista().chiediCap()));
        } while (comuni.isEmpty() || vista.conferma("setup.altro_comune"));
        return servizi.corpoDati().nuovaConfigurazione(provincia, comuni, false);
    }

    // ------------------------------------------------------------------ da file

    private void importaDaFile() {
        vista.spiegazioneImport(ImportatoreXml.RISORSA_DEMO);
        DatiIniziali dati = riprova(() -> importatore.leggi(percorso(vista.chiediPercorso())));
        configura(dati, "setup.import.conferma");
    }

    private void datiDimostrativi() {
        configura(importatore.datiDimostrativi(), "setup.demo.conferma");
    }

    private void configura(DatiIniziali dati, String chiaveConferma) {
        editor.vista().anteprima(dati);
        if (!vista.conferma(chiaveConferma)) {
            throw new OperazioneAnnullataException();
        }
        servizi.corpoDati().configura(dati, false);
        vista.configurazioneCompletata(servizi.sistema().ciclo());
        vista.passwordVolontari();
    }

    /** Accetta percorsi tra virgolette (copiati dal file manager) e con "~" per la cartella home. */
    static Path percorso(String testo) {
        String p = testo.strip();
        if (p.length() >= 2 && (p.startsWith("\"") && p.endsWith("\"") || p.startsWith("'") && p.endsWith("'"))) {
            p = p.substring(1, p.length() - 1);
        }
        if (p.equals("~") || p.startsWith("~/") || p.startsWith("~\\")) {
            p = System.getProperty("user.home") + p.substring(1);
        }
        try {
            return Path.of(p);
        } catch (InvalidPathException e) {
            throw new EccezioneDominio("err.import.percorso_non_valido", testo);
        }
    }
}
