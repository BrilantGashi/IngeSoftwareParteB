package it.unibs.ingsw.visite.persistence;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** DAO delle date precluse. */
public final class CalendarioDao {

    public List<LocalDate> carica(Connection c) throws SQLException {
        List<LocalDate> date = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement("SELECT data FROM data_preclusa ORDER BY data");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                date.add(rs.getObject("data", LocalDate.class));
            }
        }
        return date;
    }

    public void inserisci(Connection c, LocalDate data) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO data_preclusa (data) VALUES (?)")) {
            ps.setObject(1, data);
            ps.executeUpdate();
        }
    }

    public void elimina(Connection c, LocalDate data) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM data_preclusa WHERE data = ?")) {
            ps.setObject(1, data);
            Jdbc.aggiornaUna(ps, "eliminazione data preclusa");
        }
    }
}
