package it.unibs.ingsw.visite.app;

import it.unibs.ingsw.visite.i18n.Lingua;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

class ConfigurazioneTest {

    private static Configurazione leggi(Map<String, String> ambiente, String... argomenti) {
        return Configurazione.leggi(argomenti, ambiente);
    }

    private static String errore(String... argomenti) {
        return assertThrows(EccezioneConfigurazione.class, () -> Configurazione.leggi(argomenti, Map.of())).chiave();
    }

    @Test
    void senzaOpzioniUsaUnDatabaseH2Locale() {
        assumeFalse(Files.exists(Configurazione.FILE_PREDEFINITO), "è presente un file di configurazione locale");
        Configurazione c = leggi(Map.of());
        assertEquals(Configurazione.URL_PREDEFINITO, c.dbUrl());
        assertEquals("sa", c.dbUtente());
        assertEquals("", c.dbPassword());
        assertEquals(Optional.empty(), c.lingua(), "la lingua viene chiesta all'avvio");
        assertEquals(Optional.empty(), c.oggi());
        assertEquals(Optional.empty(), c.colori());
        assertFalse(c.ascii() || c.debug() || c.demo());
        assertEquals(Configurazione.Comando.AVVIA, c.comando());
    }

    @Test
    void opzioniDaRigaDiComando() {
        Configurazione c = leggi(Map.of(), "--demo", "--lang=en", "--today", "2027-01-15", "--no-color", "--ascii", "--debug");
        assertTrue(c.demo() && c.ascii() && c.debug());
        assertEquals(Configurazione.URL_DEMO, c.dbUrl());
        assertEquals(Optional.of(Lingua.INGLESE), c.lingua());
        assertEquals(Optional.of(LocalDate.of(2027, 1, 15)), c.oggi());
        assertEquals(Optional.of(false), c.colori());
        assertEquals(Optional.of(true), leggi(Map.of(), "--color").colori());
        assertEquals(Optional.of(Lingua.ITALIANO), leggi(Map.of(), "--lang", "Italiano").lingua());
    }

    @Test
    void rigaDiComandoPoiVariabiliDAmbientePoiFile(@TempDir Path cartella) throws IOException {
        Path file = Files.writeString(cartella.resolve("visite.properties"),
                "db.url=jdbc:mysql://file/visite\ndb.user=da_file\ndb.password=pw_file\napp.lang=en\n");
        String config = "--config=" + file;

        Configurazione soloFile = leggi(Map.of(), config);
        assertEquals("jdbc:mysql://file/visite", soloFile.dbUrl());
        assertEquals("da_file", soloFile.dbUtente());
        assertEquals("pw_file", soloFile.dbPassword());
        assertEquals(Optional.of(Lingua.INGLESE), soloFile.lingua());

        Map<String, String> ambiente = Map.of("VISITE_DB_URL", "jdbc:mysql://env/visite", "VISITE_LANG", "it",
                "VISITE_TODAY", "2027-03-01");
        Configurazione conAmbiente = leggi(ambiente, config);
        assertEquals("jdbc:mysql://env/visite", conAmbiente.dbUrl());
        assertEquals("da_file", conAmbiente.dbUtente());
        assertEquals(Optional.of(Lingua.ITALIANO), conAmbiente.lingua());
        assertEquals(Optional.of(LocalDate.of(2027, 3, 1)), conAmbiente.oggi());

        Configurazione conOpzioni = leggi(ambiente, config, "--db-url", "jdbc:mysql://cli/visite", "--lang=en");
        assertEquals("jdbc:mysql://cli/visite", conOpzioni.dbUrl());
        assertEquals(Optional.of(Lingua.INGLESE), conOpzioni.lingua());

        Path vuoto = Files.writeString(cartella.resolve("vuoto.properties"), "");
        assertEquals("", leggi(Map.of(), "--config=" + vuoto, "--db-url=jdbc:mysql://localhost/visite").dbUtente());
        assertEquals("sa", leggi(Map.of(), "--config=" + vuoto, "--db-url=jdbc:h2:mem:x").dbUtente());
    }

    @Test
    void aiutoEVersione() {
        assertEquals(Configurazione.Comando.AIUTO, leggi(Map.of(), "-h").comando());
        assertEquals(Configurazione.Comando.AIUTO, leggi(Map.of(), "--help", "--lang=en").comando());
        assertEquals(Configurazione.Comando.VERSIONE, leggi(Map.of(), "-v").comando());
        assertEquals(Configurazione.Comando.VERSIONE, leggi(Map.of(), "--version").comando());
    }

    @Test
    void erroriDiConfigurazione(@TempDir Path cartella) {
        assertEquals("err.cli.opzione_sconosciuta", errore("--bogus"));
        assertEquals("err.cli.opzione_sconosciuta", errore("demo"));
        assertEquals("err.cli.senza_valore", errore("--demo=si"));
        assertEquals("err.cli.valore_mancante", errore("--lang"));
        assertEquals("err.cli.valore_mancante", errore("--lang", "--demo"));
        assertEquals("err.cli.lingua", errore("--lang=de"));
        assertEquals("err.cli.data", errore("--today=2026-13-01"));
        assertEquals("err.cli.file_config", errore("--config=" + cartella.resolve("manca.properties")));
    }
}
