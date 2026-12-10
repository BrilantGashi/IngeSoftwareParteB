package it.unibs.ingsw.visite.controller;

import it.unibs.ingsw.visite.model.Visita;
import it.unibs.ingsw.visite.model.Volontario;
import it.unibs.ingsw.visite.service.ServizioDisponibilita;
import it.unibs.ingsw.visite.view.SelettoreGiorni;
import it.unibs.ingsw.visite.view.VistaVolontario;
import it.unibs.ingsw.visite.view.console.Menu;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.SortedSet;

/** Casi d'uso del volontario: tipi di visita, disponibilità e visite da guidare. */
public final class ControllerVolontario extends ControllerBase {

    private final Volontario utente;
    private final VistaVolontario vista;
    private final SelettoreGiorni selettore;

    public ControllerVolontario(Contesto contesto, Volontario utente) {
        super(contesto);
        this.utente = utente;
        this.vista = new VistaVolontario(console);
        this.selettore = new SelettoreGiorni(console);
    }

    private ServizioDisponibilita servizio() {
        return servizi.disponibilita();
    }

    public void avvia() {
        if (servizio().raccoltaAperta()) {
            YearMonth mese = servizio().mese();
            vista.info("volontario.raccolta_aperta", mese,
                    console.msg().plurale("conteggio.giorni", servizio().disponibilita(utente).size()));
        }
        cicloMenu(this::menu);
    }

    private Menu menu() {
        YearMonth mese = servizio().mese();
        Menu menu = new Menu(t("menu.volontario.titolo", utente.username()), t("menu.logout"));
        if (servizio().raccoltaAperta()) {
            menu.voceEvidenziata(t("menu.vol.disponibilita", mese),
                    console.msg().plurale("menu.vol.disponibilita_nota", servizio().disponibilita(utente).size()),
                    this::dichiaraDisponibilita);
        } else {
            menu.voce(t("menu.vol.disponibilita", mese), t("menu.vol.raccolta_chiusa"), this::dichiaraDisponibilita);
        }
        return menu
                .voce(t("menu.vol.visite"), this::visite)
                .voce(t("menu.vol.tipi"), this::tipi)
                .gruppo(t("menu.gruppo.account"))
                .voce(t("menu.cambia_password"), () -> cambiaPassword(utente))
                .voce(t("menu.lingua"), this::cambiaLingua);
    }

    private void tipi() {
        vista.tipiAssegnati(servizi.sistema().corpoDati().tipiAttiviDi(utente));
    }

    private void dichiaraDisponibilita() {
        YearMonth mese = servizio().mese();
        SortedSet<LocalDate> selezionabili = servizio().giorniSelezionabili(utente);
        SortedSet<LocalDate> attuali = servizio().disponibilita(utente);
        SortedSet<LocalDate> precluse = servizi.sistema().calendario().precluseNelMese(mese);
        if (!servizio().raccoltaAperta()) {
            vista.raccoltaChiusa(mese);
            return;
        }
        if (selezionabili.isEmpty()) {
            vista.nessunGiornoSelezionabile(mese);
            return;
        }
        SortedSet<LocalDate> scelte = selettore.seleziona(new SelettoreGiorni.Richiesta(mese, selezionabili, precluse,
                attuali, t("volontario.disponibilita.titolo", mese), t("volontario.legenda")));
        servizio().impostaDisponibilita(utente, scelte);
        vista.disponibilitaSalvate(mese, scelte.size());
    }

    private void visite() {
        LocalDate oggi = servizi.ciclo().oggi();
        List<Visita> visite = servizi.sistema().archivio().guidateDa(utente).stream()
                .filter(v -> !v.data().isBefore(oggi))
                .toList();
        vista.visiteAssegnate(visite);
    }
}
