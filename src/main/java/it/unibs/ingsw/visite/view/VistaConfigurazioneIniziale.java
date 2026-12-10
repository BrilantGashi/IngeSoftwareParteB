package it.unibs.ingsw.visite.view;

import it.unibs.ingsw.visite.model.CicloMensile;
import it.unibs.ingsw.visite.view.console.Console;

/** Schermate della configurazione iniziale del sistema. */
public final class VistaConfigurazioneIniziale extends VistaBase {

    public VistaConfigurazioneIniziale(Console console) {
        super(console);
    }

    public void introduzione() {
        console.sezione(t("setup.titolo"));
        console.paragrafo(t("setup.introduzione"));
    }

    /** Intestazione di un passo: "Passo 2 di 4 · Parametri". */
    public void passo(int numero, int totale, String titolo) {
        console.sezione(t("setup.passo", numero, totale, titolo));
    }

    public String chiediProvincia() {
        nota("setup.ambito.spiegazione");
        nota("input.suggerimento_annulla");
        return console.chiediTesto(t("setup.provincia"));
    }

    public void comuneDuplicato(String nome) {
        console.errore(t("err.ambito.comune_duplicato", nome));
    }

    public int chiediMaxPersone(int limite) {
        nota("setup.max_persone.spiegazione");
        return console.chiediIntero(t("setup.max_persone", limite), 1, limite);
    }

    public void spiegazioneLuoghi() {
        nota("setup.luoghi.spiegazione");
    }

    public void luogoScartato() {
        nota("setup.luogo_scartato");
    }

    public void spiegazioneImport(String esempio) {
        nota("setup.import.spiegazione", esempio);
        nota("input.suggerimento_annulla");
    }

    public String chiediPercorso() {
        return console.chiediTesto(t("setup.import.percorso"));
    }

    public void configurazioneCompletata(CicloMensile ciclo) {
        console.riga();
        successo("setup.completata");
        info("setup.prossimo_passo", ciclo.meseDisponibilita());
    }

    public void passwordVolontari() {
        nota("setup.password_volontari");
    }
}
