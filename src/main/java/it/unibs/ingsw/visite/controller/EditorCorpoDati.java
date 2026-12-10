package it.unibs.ingsw.visite.controller;

import it.unibs.ingsw.visite.model.Luogo;
import it.unibs.ingsw.visite.model.TipoVisita;
import it.unibs.ingsw.visite.model.Volontario;
import it.unibs.ingsw.visite.service.BozzaCorpoDati;
import it.unibs.ingsw.visite.view.VistaCorpoDati;
import it.unibs.ingsw.visite.view.VistaCorpoDati.DatiLuogo;
import it.unibs.ingsw.visite.view.VistaCorpoDati.Esistente;
import it.unibs.ingsw.visite.view.VistaCorpoDati.Nuovo;
import it.unibs.ingsw.visite.view.VistaCorpoDati.SceltaVolontario;
import it.unibs.ingsw.visite.view.console.OperazioneAnnullataException;

import java.util.List;

/**
 * Inserimento guidato di luoghi, tipi di visita e volontari in una {@link BozzaCorpoDati}, usato sia
 * nella configurazione iniziale sia nella fase di modifica del corpo dati.
 * <p>
 * Ogni elemento nasce completo: un luogo ha almeno un tipo di visita e un tipo almeno un volontario.
 * Se l'utente annulla a metà, la bozza torna esattamente com'era (punti di ripristino), così non
 * restano mai elementi incompleti; annullare un elemento aggiuntivo scarta solo quello.
 */
final class EditorCorpoDati extends ControllerBase {

    private final VistaCorpoDati vista;

    EditorCorpoDati(Contesto contesto) {
        super(contesto);
        this.vista = new VistaCorpoDati(console);
    }

    VistaCorpoDati vista() {
        return vista;
    }

    /** Nuovo luogo con i suoi tipi di visita (almeno uno), ciascuno con i suoi volontari (almeno uno). */
    Luogo nuovoLuogo(BozzaCorpoDati bozza) {
        BozzaCorpoDati.Punto punto = bozza.punto();
        try {
            Luogo luogo = riprova(() -> {
                DatiLuogo dati = vista.chiediLuogo(bozza.ambito().comuni());
                return bozza.nuovoLuogo(dati.nome(), dati.descrizione(), dati.indirizzo());
            });
            vista.successo("form.luogo.aggiunto", luogo.nome());
            int tipi = 0;
            do {
                try {
                    nuovoTipo(bozza, luogo);
                    tipi++;
                } catch (OperazioneAnnullataException e) {
                    if (tipi == 0) {
                        throw e;
                    }
                    vista.nota("form.tipo.scartato");
                }
            } while (vista.altro("form.altro_tipo"));
            return luogo;
        } catch (OperazioneAnnullataException e) {
            bozza.ripristina(punto);
            throw e;
        }
    }

    /** Nuovo tipo di visita nel luogo indicato, con almeno un volontario. */
    TipoVisita nuovoTipo(BozzaCorpoDati bozza, Luogo luogo) {
        BozzaCorpoDati.Punto punto = bozza.punto();
        try {
            TipoVisita tipo = riprova(() -> bozza.nuovoTipo(luogo, vista.chiediTipoVisita(luogo.nome())));
            vista.successo("form.tipo.aggiunto", tipo.titolo());
            associaVolontari(bozza, tipo);
            return tipo;
        } catch (OperazioneAnnullataException e) {
            bozza.ripristina(punto);
            throw e;
        }
    }

    /**
     * Associa uno o più volontari al tipo di visita. Annullare il primo annulla l'operazione,
     * annullare uno dei successivi scarta solo quello.
     */
    void associaVolontari(BozzaCorpoDati bozza, TipoVisita tipo) {
        int associati = 0;
        do {
            try {
                Volontario volontario = associaVolontario(bozza, tipo);
                vista.successo("form.volontario.associato", volontario.username(), tipo.titolo());
                associati++;
            } catch (OperazioneAnnullataException e) {
                if (associati == 0) {
                    throw e;
                }
                vista.nota("form.volontario.scartato");
            }
        } while (vista.altro("form.altro_volontario"));
    }

    private Volontario associaVolontario(BozzaCorpoDati bozza, TipoVisita tipo) {
        return riprova(() -> {
            List<Volontario> disponibili = bozza.volontariDisponibili().stream()
                    .filter(v -> !bozza.associato(tipo, v))
                    .toList();
            SceltaVolontario scelta = vista.chiediVolontario(tipo.titolo(), disponibili, bozza::verificaNuovoUsername);
            Volontario volontario;
            if (scelta instanceof Esistente esistente) {
                volontario = esistente.volontario();
            } else {
                Nuovo nuovo = (Nuovo) scelta;
                volontario = bozza.nuovoVolontario(nuovo.username(), nuovo.passwordIniziale());
            }
            bozza.associa(tipo, volontario);
            return volontario;
        });
    }
}
