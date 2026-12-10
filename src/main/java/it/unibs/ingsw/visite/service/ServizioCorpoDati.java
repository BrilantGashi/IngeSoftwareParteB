package it.unibs.ingsw.visite.service;

import it.unibs.ingsw.visite.model.AmbitoTerritoriale;
import it.unibs.ingsw.visite.model.CicloMensile;
import it.unibs.ingsw.visite.model.Comune;
import it.unibs.ingsw.visite.model.EccezioneDominio;
import it.unibs.ingsw.visite.model.EffettiRimozione;
import it.unibs.ingsw.visite.model.FaseCiclo;
import it.unibs.ingsw.visite.model.Indirizzo;
import it.unibs.ingsw.visite.model.Luogo;
import it.unibs.ingsw.visite.model.ParametriSistema;
import it.unibs.ingsw.visite.model.Sistema;
import it.unibs.ingsw.visite.model.TipoVisita;
import it.unibs.ingsw.visite.model.Volontario;
import it.unibs.ingsw.visite.persistence.Persistenza;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/**
 * Casi d'uso del configuratore sul corpo dati: configurazione iniziale (guidata o da file),
 * aggiunte e rimozioni durante la fase di modifica del ciclo mensile.
 */
public final class ServizioCorpoDati {

    private final Sistema sistema;
    private final Persistenza persistenza;
    private final CifratorePassword cifratore;
    private final Clock orologio;

    public ServizioCorpoDati(Sistema sistema, Persistenza persistenza, CifratorePassword cifratore, Clock orologio) {
        this.sistema = sistema;
        this.persistenza = persistenza;
        this.cifratore = cifratore;
        this.orologio = orologio;
    }

    // ------------------------------------------------------------------ configurazione iniziale

    /**
     * Inizia la configurazione iniziale definendo l'ambito territoriale.
     *
     * @param credenzialiDefinitive se vero i volontari creati non dovranno cambiare password al primo accesso
     */
    public BozzaCorpoDati nuovaConfigurazione(String provincia, List<DatiIniziali.Comune> comuni,
                                              boolean credenzialiDefinitive) {
        verificaNonConfigurato();
        List<Comune> elenco = comuni.stream().map(c -> new Comune(0, c.nome(), c.cap())).toList();
        AmbitoTerritoriale ambito = new AmbitoTerritoriale(0, provincia, elenco);
        return new BozzaCorpoDati(sistema, cifratore, ambito, true, !credenzialiDefinitive);
    }

    /** Salva ambito, parametri e corpo dati iniziale in un'unica transazione e avvia il ciclo mensile. */
    public void confermaConfigurazione(BozzaCorpoDati bozza, ParametriSistema parametri) {
        verificaNonConfigurato();
        if (!bozza.ambitoNuovo()) {
            throw new IllegalArgumentException("la bozza non è una configurazione iniziale");
        }
        if (bozza.nuoviLuoghi().isEmpty()) {
            throw new EccezioneDominio("err.setup.nessun_luogo");
        }
        bozza.verificaCompleta();
        CicloMensile ciclo = CicloMensile.iniziale(LocalDate.now(orologio));
        persistenza.database().inTransazione(c -> {
            bozza.persisti(c, persistenza);
            persistenza.parametri().salvaParametri(c, parametri);
            persistenza.parametri().salvaCiclo(c, ciclo);
        });
        bozza.applica();
        sistema.impostaParametri(parametri);
        sistema.impostaCiclo(ciclo);
    }

    /** Configurazione iniziale a partire da una descrizione completa (file XML o dati dimostrativi). */
    public void configura(DatiIniziali dati, boolean credenzialiDefinitive) {
        BozzaCorpoDati bozza = nuovaConfigurazione(dati.provincia(), dati.comuni(), credenzialiDefinitive);
        ParametriSistema parametri = new ParametriSistema(dati.maxPersonePerIscrizione());
        for (DatiIniziali.Luogo luogo : dati.luoghi()) {
            try {
                compila(bozza, luogo);
            } catch (EccezioneDominio e) {
                throw new EccezioneDominio("err.import.nel_luogo", luogo.nome(), e);
            }
        }
        confermaConfigurazione(bozza, parametri);
    }

    private static void compila(BozzaCorpoDati bozza, DatiIniziali.Luogo dati) {
        Indirizzo indirizzo = new Indirizzo(dati.tipoStrada(), dati.nomeStrada(), dati.civico(), bozza.comune(dati.comune()));
        Luogo luogo = bozza.nuovoLuogo(dati.nome(), dati.descrizione(), indirizzo);
        for (DatiIniziali.TipoVisita datiTipo : dati.tipi()) {
            TipoVisita tipo = bozza.nuovoTipo(luogo, datiTipo.dati());
            for (DatiIniziali.Volontario v : datiTipo.volontari()) {
                bozza.associa(tipo, bozza.volontario(v.username(), v.passwordIniziale()));
            }
        }
    }

    private void verificaNonConfigurato() {
        if (sistema.corpoDati().ambitoDefinito()) {
            throw new EccezioneDominio("err.setup.gia_configurato");
        }
    }

    // ------------------------------------------------------------------ modifiche (fase MODIFICA_CORPO_DATI)

    public BozzaCorpoDati nuovaModifica() {
        sistema.ciclo().richiediFase(FaseCiclo.MODIFICA_CORPO_DATI);
        AmbitoTerritoriale ambito = sistema.corpoDati().ambito().orElseThrow();
        return new BozzaCorpoDati(sistema, cifratore, ambito, false, true);
    }

    public void confermaModifica(BozzaCorpoDati bozza) {
        sistema.ciclo().richiediFase(FaseCiclo.MODIFICA_CORPO_DATI);
        if (bozza.ambitoNuovo()) {
            throw new IllegalArgumentException("una modifica non può ridefinire l'ambito territoriale");
        }
        bozza.verificaCompleta();
        if (bozza.vuota()) {
            return;
        }
        persistenza.database().inTransazione(c -> bozza.persisti(c, persistenza));
        bozza.applica();
    }

    public EffettiRimozione effettiRimozione(Luogo luogo) {
        return sistema.corpoDati().effettiRimozione(luogo, sistema.utenti().volontariAttivi());
    }

    public EffettiRimozione effettiRimozione(TipoVisita tipo) {
        return sistema.corpoDati().effettiRimozione(tipo, sistema.utenti().volontariAttivi());
    }

    public EffettiRimozione effettiRimozione(Volontario volontario) {
        return sistema.corpoDati().effettiRimozione(volontario, sistema.utenti().volontariAttivi());
    }

    /**
     * Disattiva gli elementi indicati (rimozione logica: lo storico delle visite resta consultabile).
     * Le visite già pianificate non cambiano: la rimozione ha effetto dal prossimo piano.
     */
    public void rimuovi(EffettiRimozione effetti) {
        sistema.ciclo().richiediFase(FaseCiclo.MODIFICA_CORPO_DATI);
        if (effetti.vuoto()) {
            return;
        }
        persistenza.database().inTransazione(c -> {
            for (TipoVisita t : effetti.tipi()) {
                persistenza.tipi().disattiva(c, t);
            }
            for (Luogo l : effetti.luoghi()) {
                persistenza.luoghi().disattiva(c, l);
            }
            for (Volontario v : effetti.volontari()) {
                persistenza.utenti().disattiva(c, v);
            }
        });
        effetti.tipi().forEach(TipoVisita::disattiva);
        effetti.luoghi().forEach(Luogo::disattiva);
        effetti.volontari().forEach(Volontario::disattiva);
    }
}
