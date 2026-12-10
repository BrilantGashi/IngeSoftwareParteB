package it.unibs.ingsw.visite.service;

import it.unibs.ingsw.visite.model.Sistema;
import it.unibs.ingsw.visite.persistence.Persistenza;

import java.time.Clock;

/** Insieme dei servizi applicativi che lavorano sullo stesso modello e sullo stesso database. */
public record Servizi(Sistema sistema,
                      Clock orologio,
                      ServizioAccesso accesso,
                      ServizioCorpoDati corpoDati,
                      ServizioCiclo ciclo,
                      ServizioDisponibilita disponibilita,
                      ServizioIscrizioni iscrizioni) {

    public static Servizi crea(Sistema sistema, Persistenza persistenza, CifratorePassword cifratore, Clock orologio) {
        return new Servizi(sistema, orologio,
                new ServizioAccesso(sistema, persistenza, cifratore),
                new ServizioCorpoDati(sistema, persistenza, cifratore, orologio),
                new ServizioCiclo(sistema, persistenza, orologio),
                new ServizioDisponibilita(sistema, persistenza),
                new ServizioIscrizioni(sistema, persistenza, orologio));
    }
}
