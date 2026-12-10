package it.unibs.ingsw.visite.persistence;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/** Piccole utilità JDBC condivise dai DAO. */
final class Jdbc {

    private Jdbc() {
    }

    /** Legge la chiave generata dall'ultimo INSERT (statement preparato con RETURN_GENERATED_KEYS). */
    static long chiaveGenerata(PreparedStatement ps) throws SQLException {
        try (ResultSet chiavi = ps.getGeneratedKeys()) {
            if (!chiavi.next()) {
                throw new SQLException("il database non ha restituito la chiave generata");
            }
            return chiavi.getLong(1);
        }
    }

    /** Esegue un UPDATE/DELETE che deve toccare esattamente una riga. */
    static void aggiornaUna(PreparedStatement ps, String descrizione) throws SQLException {
        int righe = ps.executeUpdate();
        if (righe != 1) {
            throw new SQLException(descrizione + ": attesa 1 riga, aggiornate " + righe);
        }
    }
}
