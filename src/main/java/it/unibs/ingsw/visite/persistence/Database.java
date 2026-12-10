package it.unibs.ingsw.visite.persistence;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Accesso al database via JDBC. Ogni unità di lavoro apre la propria connessione e la chiude al termine
 * (niente connessione condivisa che si chiude sotto i piedi di chi la sta usando); le scritture avvengono
 * in un'unica transazione: o vanno a buon fine tutte, o nessuna.
 */
public final class Database {

    /** Lavoro di sola lettura che restituisce un risultato. */
    @FunctionalInterface
    public interface Lettura<T> {
        T esegui(Connection connessione) throws SQLException;
    }

    /** Lavoro di scrittura eseguito in transazione. */
    @FunctionalInterface
    public interface Scrittura {
        void esegui(Connection connessione) throws SQLException;
    }

    private static final String SCHEMA = "/db/schema.sql";

    private final String url;
    private final String utente;
    private final String password;

    public Database(String url, String utente, String password) {
        this.url = Objects.requireNonNull(url, "url");
        this.utente = utente == null ? "" : utente;
        this.password = password == null ? "" : password;
    }

    public String url() {
        return url;
    }

    public boolean h2() {
        return url.startsWith("jdbc:h2:");
    }

    /** Descrizione leggibile della sorgente dati, senza credenziali: "H2 · ./data/visite-guidate". */
    public String descrizione() {
        String senzaParametri = url.split(";", 2)[0];
        if (senzaParametri.startsWith("jdbc:h2:mem:")) {
            return "H2 · in-memory";
        }
        if (senzaParametri.startsWith("jdbc:h2:")) {
            return "H2 · " + senzaParametri.substring("jdbc:h2:".length());
        }
        if (senzaParametri.startsWith("jdbc:mysql://")) {
            return "MySQL · " + senzaParametri.substring("jdbc:mysql://".length()).split("\\?", 2)[0];
        }
        return senzaParametri;
    }

    public <T> T leggi(Lettura<T> lavoro) {
        try (Connection c = apri()) {
            return lavoro.esegui(c);
        } catch (SQLException e) {
            throw traduci(e);
        }
    }

    /** Esegue il lavoro in una transazione: commit se termina normalmente, rollback altrimenti. */
    public void inTransazione(Scrittura lavoro) {
        try (Connection c = apri()) {
            c.setAutoCommit(false);
            try {
                lavoro.esegui(c);
                c.commit();
            } catch (SQLException | RuntimeException e) {
                annulla(c, e);
                throw e;
            }
        } catch (SQLException e) {
            throw traduci(e);
        }
    }

    /** Crea le tabelle mancanti eseguendo lo script {@code db/schema.sql}. */
    public void inizializzaSchema() {
        List<String> istruzioni = istruzioniSchema();
        inTransazione(c -> {
            try (Statement st = c.createStatement()) {
                for (String sql : istruzioni) {
                    st.execute(sql);
                }
            }
        });
    }

    static List<String> istruzioniSchema() {
        String script;
        try (InputStream in = Database.class.getResourceAsStream(SCHEMA)) {
            if (in == null) {
                throw new IllegalStateException("risorsa mancante: " + SCHEMA);
            }
            script = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        StringBuilder senzaCommenti = new StringBuilder();
        for (String riga : script.split("\\R")) {
            if (!riga.strip().startsWith("--")) {
                senzaCommenti.append(riga).append('\n');
            }
        }
        List<String> istruzioni = new ArrayList<>();
        for (String parte : senzaCommenti.toString().split(";")) {
            if (!parte.isBlank()) {
                istruzioni.add(parte.strip());
            }
        }
        return istruzioni;
    }

    private Connection apri() throws SQLException {
        return DriverManager.getConnection(url, utente, password);
    }

    private static void annulla(Connection c, Exception causa) {
        try {
            c.rollback();
        } catch (SQLException e) {
            causa.addSuppressed(e);
        }
    }

    /** Traduce gli errori più comuni in messaggi utili all'utente. */
    EccezionePersistenza traduci(SQLException e) {
        String stato = e.getSQLState() == null ? "" : e.getSQLState();
        int codice = e.getErrorCode();
        if (h2() && codice == 90020) {
            return new EccezionePersistenza("err.db.in_uso", e, descrizione());
        }
        if (codice == 1045 || stato.startsWith("28")) {
            return new EccezionePersistenza("err.db.accesso_negato", e, descrizione());
        }
        if (codice == 1049) {
            return new EccezionePersistenza("err.db.inesistente", e, descrizione());
        }
        if (stato.startsWith("08") || e.getMessage() != null && e.getMessage().contains("No suitable driver")) {
            return new EccezionePersistenza("err.db.connessione", e, descrizione());
        }
        if (stato.startsWith("23")) {
            return new EccezionePersistenza("err.db.vincolo", e);
        }
        return new EccezionePersistenza("err.db.generico", e, e.getMessage());
    }
}
