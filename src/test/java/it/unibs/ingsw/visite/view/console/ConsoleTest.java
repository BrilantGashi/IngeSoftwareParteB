package it.unibs.ingsw.visite.view.console;

import it.unibs.ingsw.visite.i18n.Lingua;
import it.unibs.ingsw.visite.i18n.Messaggi;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;
import java.time.MonthDay;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConsoleTest {

    private TerminaleScriptato terminale;

    private Console console(String... risposte) {
        terminale = new TerminaleScriptato(risposte);
        return new Console(terminale, new Stile(false), Simboli.ASCII, new Messaggi(Lingua.ITALIANO), 80);
    }

    private int occorrenze(String testo) {
        return terminale.uscita().split(Pattern.quote(testo), -1).length - 1;
    }

    @Test
    void richiedeUnNumeroFinchENonEValido() {
        Console console = console("tre", "12", " 3 ");
        assertEquals(3, console.chiediIntero("Quanti?", 1, 5));
        assertEquals(2, occorrenze(console.msg().t("err.input.intero", 1, 5)));
    }

    @Test
    void annullaInterrompeLOperazioneInEntrambeLeLingue() {
        assertThrows(OperazioneAnnullataException.class, () -> console("Annulla").chiediTesto("Nome?"));
        assertThrows(OperazioneAnnullataException.class, () -> console("cancel").chiediIntero("Quanti?", 1, 3));
        assertThrows(OperazioneAnnullataException.class, () -> console("annulla").chiediPassword("Password?"));
    }

    @Test
    void laFineDellInputVienePropagata() {
        assertThrows(FineInputException.class, () -> console().chiediTesto("Nome?"));
    }

    @Test
    void confermeInItalianoEInInglese() {
        assertTrue(console("forse", "s").chiediConferma("Procedo?"));
        assertEquals(1, occorrenze(new Messaggi(Lingua.ITALIANO).t("err.input.si_no")));
        assertTrue(console("Yes").chiediConferma("Procedo?"));
        assertFalse(console("n").chiediConferma("Procedo?"));
    }

    @Test
    void rispostaFacoltativaVuota() {
        assertEquals(OptionalInt.empty(), console("").chiediInteroFacoltativo("Quanti?", 1, 3));
        assertEquals(Optional.empty(), console("  ").chiediTestoFacoltativo("Note?"));
        assertEquals("Castello", console("", "Castello").chiediTesto("Nome?"));
    }

    @Test
    void scegliMostraLeOpzioniNumerateEZeroAnnulla() {
        Console console = console("2");
        assertEquals(Optional.of("Museo"), console.scegli("Quale?", List.of("Castello", "Museo"), s -> s));
        assertTrue(terminale.uscita().contains("1  Castello"));
        assertTrue(terminale.uscita().contains("2  Museo"));
        assertEquals(Optional.empty(), console("0").scegli("Quale?", List.of("Castello"), s -> s));
    }

    @Test
    void interpretaOreEGiorni() {
        assertEquals(Optional.of(LocalTime.of(9, 0)), Console.ora("9"));
        assertEquals(Optional.of(LocalTime.of(9, 30)), Console.ora("9.30"));
        assertEquals(Optional.of(LocalTime.of(21, 5)), Console.ora(" 21:05 "));
        assertEquals(Optional.empty(), Console.ora("24:00"));
        assertEquals(Optional.empty(), Console.ora("9:5"));
        assertEquals(Optional.of(MonthDay.of(2, 29)), Console.giornoMese("29/2"));
        assertEquals(Optional.of(MonthDay.of(11, 1)), Console.giornoMese("1-11"));
        assertEquals(Optional.empty(), Console.giornoMese("31/4"));
        assertEquals(Optional.empty(), Console.giornoMese("domani"));
    }

    @Test
    void interpretaSelezioniMultiple() {
        assertEquals(Optional.of(new TreeSet<>(Set.of(1, 3, 5, 6, 7))), Console.selezione("1 3 5-7", 1, 10));
        assertEquals(Optional.of(new TreeSet<>(Set.of(1, 2, 3))), Console.selezione("3,2;1", 1, 10));
        assertEquals(Optional.of(new TreeSet<Integer>()), Console.selezione("  ", 1, 10));
        assertEquals(Optional.empty(), Console.selezione("0", 1, 10));
        assertEquals(Optional.empty(), Console.selezione("7-3", 1, 10));
        assertEquals(Optional.empty(), Console.selezione("1 x", 1, 10));
        assertEquals(Optional.empty(), Console.selezione("9-11", 1, 10));
    }
}
