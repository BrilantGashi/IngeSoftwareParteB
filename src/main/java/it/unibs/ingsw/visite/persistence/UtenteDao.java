package it.unibs.ingsw.visite.persistence;

import it.unibs.ingsw.visite.model.Ruolo;
import it.unibs.ingsw.visite.model.Utente;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** DAO degli utenti (tabella {@code utente}). */
public final class UtenteDao {

    public List<Utente> caricaTutti(Connection c) throws SQLException {
        String sql = "SELECT id, username, password_hash, ruolo, attivo, cambio_password FROM utente ORDER BY id";
        List<Utente> utenti = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                utenti.add(Utente.crea(
                        Ruolo.valueOf(rs.getString("ruolo")),
                        rs.getLong("id"),
                        rs.getString("username"),
                        rs.getString("password_hash"),
                        rs.getBoolean("attivo"),
                        rs.getBoolean("cambio_password")));
            }
        }
        return utenti;
    }

    /** @post utente.persistita() */
    public void inserisci(Connection c, Utente utente) throws SQLException {
        String sql = "INSERT INTO utente (username, password_hash, ruolo, attivo, cambio_password) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, utente.username());
            ps.setString(2, utente.passwordHash());
            ps.setString(3, utente.ruolo().name());
            ps.setBoolean(4, utente.attivo());
            ps.setBoolean(5, utente.cambioPasswordRichiesto());
            ps.executeUpdate();
            utente.assegnaId(Jdbc.chiaveGenerata(ps));
        }
    }

    public void aggiornaPassword(Connection c, Utente utente, String hash, boolean cambioRichiesto) throws SQLException {
        String sql = "UPDATE utente SET password_hash = ?, cambio_password = ? WHERE id = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, hash);
            ps.setBoolean(2, cambioRichiesto);
            ps.setLong(3, utente.id());
            Jdbc.aggiornaUna(ps, "aggiornamento password");
        }
    }

    public void disattiva(Connection c, Utente utente) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE utente SET attivo = ? WHERE id = ?")) {
            ps.setBoolean(1, false);
            ps.setLong(2, utente.id());
            Jdbc.aggiornaUna(ps, "disattivazione utente");
        }
    }
}
