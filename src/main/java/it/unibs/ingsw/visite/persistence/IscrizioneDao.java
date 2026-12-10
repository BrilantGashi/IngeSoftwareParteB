package it.unibs.ingsw.visite.persistence;

import it.unibs.ingsw.visite.model.Fruitore;
import it.unibs.ingsw.visite.model.Iscrizione;
import it.unibs.ingsw.visite.model.Visita;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;

/** DAO delle iscrizioni dei fruitori alle visite. */
public final class IscrizioneDao {

    /** Carica le iscrizioni agganciandole alle rispettive visite. */
    public void caricaIn(Connection c, Map<Long, Visita> visite, Map<Long, Fruitore> fruitori) throws SQLException {
        String sql = "SELECT id, codice, visita_id, fruitore_id, numero_persone FROM iscrizione ORDER BY id";
        try (PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Visita visita = LuogoDao.richiesto(visite, rs.getLong("visita_id"), "visita");
                Fruitore fruitore = LuogoDao.richiesto(fruitori, rs.getLong("fruitore_id"), "fruitore");
                visita.caricaIscrizione(new Iscrizione(rs.getLong("id"), rs.getString("codice"), visita, fruitore,
                        rs.getInt("numero_persone")));
            }
        }
    }

    public void inserisci(Connection c, Iscrizione iscrizione) throws SQLException {
        String sql = "INSERT INTO iscrizione (codice, visita_id, fruitore_id, numero_persone) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, iscrizione.codice());
            ps.setLong(2, iscrizione.visita().id());
            ps.setLong(3, iscrizione.fruitore().id());
            ps.setInt(4, iscrizione.numeroPersone());
            ps.executeUpdate();
            iscrizione.assegnaId(Jdbc.chiaveGenerata(ps));
        }
    }

    public void elimina(Connection c, Iscrizione iscrizione) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM iscrizione WHERE id = ?")) {
            ps.setLong(1, iscrizione.id());
            Jdbc.aggiornaUna(ps, "eliminazione iscrizione");
        }
    }
}
