package it.unibs.ingsw.visite.controller;

import it.unibs.ingsw.visite.service.Servizi;
import it.unibs.ingsw.visite.view.console.Console;

import java.util.Objects;

/**
 * Ciò che serve a ogni controller: la console (e quindi la lingua corrente) e i servizi applicativi.
 *
 * @param debug se vero gli errori inattesi mostrano anche lo stack trace
 */
public record Contesto(Console console, Servizi servizi, boolean debug) {

    public Contesto {
        Objects.requireNonNull(console, "console");
        Objects.requireNonNull(servizi, "servizi");
    }
}
