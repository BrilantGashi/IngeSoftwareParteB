package it.unibs.ingsw.visite.model;

import java.util.Locale;

/** Ruoli degli utenti del sistema. */
public enum Ruolo implements Localizzabile {
    CONFIGURATORE,
    VOLONTARIO,
    FRUITORE;

    @Override
    public String chiave() {
        return "enum.ruolo." + name().toLowerCase(Locale.ROOT);
    }
}
