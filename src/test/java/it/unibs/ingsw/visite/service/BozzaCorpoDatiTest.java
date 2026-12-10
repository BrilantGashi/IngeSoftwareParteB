package it.unibs.ingsw.visite.service;

import it.unibs.ingsw.visite.model.AmbitoTerritoriale;
import it.unibs.ingsw.visite.model.Comune;
import it.unibs.ingsw.visite.model.DatiTipoVisita;
import it.unibs.ingsw.visite.model.EccezioneDominio;
import it.unibs.ingsw.visite.model.Indirizzo;
import it.unibs.ingsw.visite.model.Luogo;
import it.unibs.ingsw.visite.model.Periodo;
import it.unibs.ingsw.visite.model.Sistema;
import it.unibs.ingsw.visite.model.TipoStrada;
import it.unibs.ingsw.visite.model.TipoVisita;
import it.unibs.ingsw.visite.model.Volontario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BozzaCorpoDatiTest {

    private final CifratorePassword cifratore = new CifratorePassword(10);
    private BozzaCorpoDati bozza;

    @BeforeEach
    void prepara() {
        AmbitoTerritoriale ambito = new AmbitoTerritoriale(0, "Brescia",
                List.of(new Comune(0, "Brescia", "25121"), new Comune(0, "Iseo", "25049")));
        bozza = new BozzaCorpoDati(new Sistema(), cifratore, ambito, true, true);
    }

    private Luogo luogo(String nome) {
        return bozza.nuovoLuogo(nome, "Descrizione", new Indirizzo(TipoStrada.VIA, "Roma", "1", bozza.comune("Brescia")));
    }

    private static DatiTipoVisita dati(String titolo, int ora) {
        return new DatiTipoVisita(titolo, "Descrizione", "Ingresso", Periodo.TUTTO_L_ANNO,
                EnumSet.of(DayOfWeek.SATURDAY), LocalTime.of(ora, 0), 60, false, 1, 10);
    }

    private static String errore(Executable azione) {
        return assertThrows(EccezioneDominio.class, azione).chiave();
    }

    @Test
    void ogniElementoVieneValidatoSubitoAncheRispettoAlRestoDellaBozza() {
        Luogo castello = luogo("Castello");
        assertEquals("err.luogo.nome_duplicato", errore(() -> luogo(" castello ")));
        bozza.nuovoTipo(castello, dati("Mattina", 10));
        assertEquals("err.tipo.conflitto_orario", errore(() -> bozza.nuovoTipo(castello, dati("Mattina bis", 10))));
        assertEquals("err.luogo.comune_fuori_ambito", errore(() -> bozza.comune("Milano")));
        bozza.nuovoVolontario("mario", null);
        assertEquals("err.username.gia_in_uso", errore(() -> bozza.verificaNuovoUsername("MARIO")));
        assertEquals("err.password.lunghezza", errore(() -> bozza.nuovoVolontario("lucia", "abc")));
    }

    @Test
    void unVolontarioIndicatoPerUsernameVieneRiutilizzato() {
        Volontario mario = bozza.volontario("mario", null);
        assertSame(mario, bozza.volontario("Mario", "ignorata"));
        assertTrue(mario.cambioPasswordRichiesto());
        assertTrue(cifratore.verifica("mario", mario.passwordHash()), "senza password iniziale coincide con lo username");
    }

    @Test
    void laBozzaECompletaSoloSeOgniElementoECollegato() {
        Luogo castello = luogo("Castello");
        assertEquals("err.luogo.senza_tipi", errore(bozza::verificaCompleta));
        TipoVisita tipo = bozza.nuovoTipo(castello, dati("Mattina", 10));
        assertEquals("err.tipo.senza_volontari", errore(bozza::verificaCompleta));
        Volontario mario = bozza.nuovoVolontario("mario", "segreta");
        Volontario lucia = bozza.nuovoVolontario("lucia", "segreta");
        bozza.associa(tipo, mario);
        assertEquals("err.volontario.senza_tipi", errore(bozza::verificaCompleta));
        bozza.associa(tipo, lucia);
        bozza.verificaCompleta();
        assertEquals("err.tipo.volontario_gia_associato", errore(() -> bozza.associa(tipo, mario)));
        assertEquals(List.of(lucia, mario), bozza.volontariDi(tipo));
    }

    @Test
    void ilPuntoDiRipristinoScartaSoloCioCheEStatoAggiuntoDopo() {
        Luogo castello = luogo("Castello");
        TipoVisita mattina = bozza.nuovoTipo(castello, dati("Mattina", 10));
        Volontario mario = bozza.nuovoVolontario("mario", null);
        bozza.associa(mattina, mario);
        BozzaCorpoDati.Punto punto = bozza.punto();

        TipoVisita sera = bozza.nuovoTipo(luogo("Museo"), dati("Sera", 20));
        bozza.associa(sera, bozza.nuovoVolontario("lucia", null));
        bozza.associa(sera, mario);

        bozza.ripristina(punto);
        assertEquals(List.of(castello), bozza.nuoviLuoghi());
        assertEquals(List.of(mattina), bozza.nuoviTipi());
        assertEquals(List.of(mario), bozza.nuoviVolontari());
        assertEquals(1, bozza.nuoveAssociazioni());
        // nomi e username scartati tornano disponibili
        luogo("Museo");
        bozza.nuovoVolontario("lucia", null);
    }
}
