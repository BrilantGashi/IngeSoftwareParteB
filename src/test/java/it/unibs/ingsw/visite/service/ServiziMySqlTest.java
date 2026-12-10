package it.unibs.ingsw.visite.service;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Le prove di {@link ServiziIntegrazioneTest} su un server MySQL reale. Si attivano solo se è indicato
 * un server di prova, per esempio:
 * <pre>
 * VISITE_TEST_MYSQL_URL=jdbc:mysql://localhost:3306 VISITE_TEST_MYSQL_USER=root VISITE_TEST_MYSQL_PASSWORD=... mvn test
 * </pre>
 * Ogni prova crea un proprio database {@code visite_test_*}, eliminato al termine.
 */
@EnabledIfEnvironmentVariable(named = "VISITE_TEST_MYSQL_URL", matches = "jdbc:mysql://.+")
class ServiziMySqlTest extends ServiziIntegrazioneTest {

    private static final String SERVER = System.getenv("VISITE_TEST_MYSQL_URL");
    private static final String PREFISSO = "visite_test_" + ProcessHandle.current().pid() + "_";
    private static final List<String> CREATI = new ArrayList<>();

    @Override
    protected String nuovoUrl(int numero) {
        String nome = PREFISSO + numero;
        CREATI.add(nome);
        return SERVER.replaceAll("/+$", "") + "/" + nome + "?createDatabaseIfNotExist=true";
    }

    @Override
    protected String utente() {
        return variabile("VISITE_TEST_MYSQL_USER", "root");
    }

    @Override
    protected String password() {
        return variabile("VISITE_TEST_MYSQL_PASSWORD", "");
    }

    @AfterAll
    static void eliminaIDatabaseDiProva() throws SQLException {
        try (Connection c = DriverManager.getConnection(SERVER.replaceAll("/+$", "") + "/",
                variabile("VISITE_TEST_MYSQL_USER", "root"), variabile("VISITE_TEST_MYSQL_PASSWORD", ""));
             Statement st = c.createStatement()) {
            for (String nome : CREATI) {
                st.executeUpdate("DROP DATABASE IF EXISTS " + nome);
            }
        }
    }

    private static String variabile(String nome, String predefinito) {
        String valore = System.getenv(nome);
        return valore == null ? predefinito : valore;
    }
}
