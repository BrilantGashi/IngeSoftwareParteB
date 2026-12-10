package it.unibs.ingsw.visite.model;

import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * Insieme degli elementi che vengono disattivati da una rimozione, comprese le conseguenze a cascata:
 * un tipo di visita senza volontari, un luogo senza tipi di visita e un volontario senza tipi di visita
 * non hanno più ragione di esistere.
 */
public record EffettiRimozione(Set<Luogo> luoghi, Set<TipoVisita> tipi, Set<Volontario> volontari) {

    public EffettiRimozione {
        luoghi = Set.copyOf(luoghi);
        tipi = Set.copyOf(tipi);
        volontari = Set.copyOf(volontari);
    }

    public boolean vuoto() {
        return luoghi.isEmpty() && tipi.isEmpty() && volontari.isEmpty();
    }

    public List<Luogo> luoghiOrdinati() {
        return luoghi.stream().sorted(Comparator.comparing(Luogo::nome)).toList();
    }

    public List<TipoVisita> tipiOrdinati() {
        return tipi.stream().sorted(Comparator.comparing(TipoVisita::titolo)).toList();
    }

    public List<Volontario> volontariOrdinati() {
        return volontari.stream().sorted(Comparator.comparing(Volontario::username)).toList();
    }
}
