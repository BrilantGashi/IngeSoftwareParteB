package it.unibs.ingsw.visite.persistence;

import it.unibs.ingsw.visite.model.Volontario;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Map;

/** DAO delle disponibilità dichiarate dai volontari. */
public final class DisponibilitaDao {

    /** Carica le disponibilità direttamente nei volontari. */
    public void caricaIn(Connection c, Map<Long, Volontario> volontari) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT volontario_id, data FROM disponibilita");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Volontario v = LuogoDao.richiesto(volontari, rs.getLong("volontario_id"), "volontario");
                v.aggiungiDisponibilita(rs.getObject("data", LocalDate.class));
            }
        }
    }

    public void inserisci(Connection c, Volontario volontario, LocalDate data) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO disponibilita (volontario_id, data) VALUES (?, ?)")) {
            ps.setLong(1, volontario.id());
            ps.setObject(2, data);
            ps.executeUpdate();
        }
    }

    public void elimina(Connection c, Volontario volontario, LocalDate data) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM disponibilita WHERE volontario_id = ? AND data = ?")) {
            ps.setLong(1, volontario.id());
            ps.setObject(2, data);
            Jdbc.aggiornaUna(ps, "eliminazione disponibilità");
        }
    }
}
