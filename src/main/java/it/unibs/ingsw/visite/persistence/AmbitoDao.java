package it.unibs.ingsw.visite.persistence;

import it.unibs.ingsw.visite.model.AmbitoTerritoriale;
import it.unibs.ingsw.visite.model.Comune;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** DAO dell'ambito territoriale e dei suoi comuni. */
public final class AmbitoDao {

    public Optional<AmbitoTerritoriale> carica(Connection c) throws SQLException {
        long id;
        String provincia;
        try (PreparedStatement ps = c.prepareStatement("SELECT id, provincia FROM ambito_territoriale ORDER BY id");
             ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) {
                return Optional.empty();
            }
            id = rs.getLong("id");
            provincia = rs.getString("provincia");
        }
        List<Comune> comuni = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement("SELECT id, nome, cap FROM comune WHERE ambito_id = ? ORDER BY nome")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    comuni.add(new Comune(rs.getLong("id"), rs.getString("nome"), rs.getString("cap")));
                }
            }
        }
        return Optional.of(new AmbitoTerritoriale(id, provincia, comuni));
    }

    /** Salva l'ambito e tutti i suoi comuni assegnando gli id. */
    public void inserisci(Connection c, AmbitoTerritoriale ambito) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO ambito_territoriale (provincia) VALUES (?)", Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, ambito.provincia());
            ps.executeUpdate();
            ambito.assegnaId(Jdbc.chiaveGenerata(ps));
        }
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO comune (ambito_id, nome, cap) VALUES (?, ?, ?)", Statement.RETURN_GENERATED_KEYS)) {
            for (Comune comune : ambito.comuni()) {
                ps.setLong(1, ambito.id());
                ps.setString(2, comune.nome());
                ps.setString(3, comune.cap());
                ps.executeUpdate();
                comune.assegnaId(Jdbc.chiaveGenerata(ps));
            }
        }
    }
}
