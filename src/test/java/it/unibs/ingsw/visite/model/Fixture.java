package it.unibs.ingsw.visite.model;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/** Costruisce entità di prova già "persistite" (con id), senza passare dal database. */
final class Fixture {

    private static final AtomicLong ID = new AtomicLong();

    private Fixture() {
    }

    static long id() {
        return ID.incrementAndGet();
    }

    static Comune comune() {
        return new Comune(id(), "Brescia", "25121");
    }

    static Luogo luogo(String nome) {
        return new Luogo(id(), nome, "Descrizione di " + nome, new Indirizzo(TipoStrada.VIA, "Roma", "1", comune()), true);
    }

    static DatiTipoVisita dati(String titolo, Periodo periodo, LocalTime inizio, int durata, int min, int max,
                               DayOfWeek primo, DayOfWeek... altri) {
        return new DatiTipoVisita(titolo, "Descrizione", "Ingresso principale", periodo, EnumSet.of(primo, altri),
                inizio, durata, false, min, max);
    }

    static TipoVisita tipo(Luogo luogo, String titolo, LocalTime inizio, int durata, DayOfWeek primo, DayOfWeek... altri) {
        return new TipoVisita(id(), luogo, dati(titolo, Periodo.TUTTO_L_ANNO, inizio, durata, 2, 10, primo, altri), true);
    }

    static Volontario volontario(String username) {
        return new Volontario(id(), username, "hash", true, false);
    }

    static Fruitore fruitore(String username) {
        return new Fruitore(id(), username, "hash", true, false);
    }

    /** Sistema configurato con un ambito di un solo comune, nella fase indicata. */
    static Sistema sistema(CicloMensile ciclo) {
        Sistema sistema = new Sistema();
        sistema.corpoDati().impostaAmbito(new AmbitoTerritoriale(id(), "Brescia", List.of(comune())));
        sistema.impostaParametri(new ParametriSistema(4));
        sistema.impostaCiclo(ciclo);
        return sistema;
    }
}
