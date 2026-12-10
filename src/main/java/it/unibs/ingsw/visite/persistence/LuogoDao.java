package it.unibs.ingsw.visite.persistence;

import it.unibs.ingsw.visite.model.Comune;
import it.unibs.ingsw.visite.model.Indirizzo;
import it.unibs.ingsw.visite.model.Luogo;
import it.unibs.ingsw.visite.model.TipoStrada;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** DAO dei luoghi. */
public final class LuogoDao {

    public List<Luogo> caricaTutti(Connection c, Map<Long, Comune> comuni) throws SQLException {
        String sql = "SELECT id, nome, descrizione, tipo_strada, nome_strada, civico, comune_id, attivo FROM luogo ORDER BY id";
        List<Luogo> luoghi = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Comune comune = richiesto(comuni, rs.getLong("comune_id"), "comune");
                Indirizzo indirizzo = new Indirizzo(TipoStrada.valueOf(rs.getString("tipo_strada")),
                        rs.getString("nome_strada"), rs.getString("civico"), comune);
                luoghi.add(new Luogo(rs.getLong("id"), rs.getString("nome"), rs.getString("descrizione"),
                        indirizzo, rs.getBoolean("attivo")));
            }
        }
        return luoghi;
    }

    public void inserisci(Connection c, Luogo luogo) throws SQLException {
        String sql = "INSERT INTO luogo (nome, descrizione, tipo_strada, nome_strada, civico, comune_id, attivo) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            Indirizzo indirizzo = luogo.indirizzo();
            ps.setString(1, luogo.nome());
            ps.setString(2, luogo.descrizione());
            ps.setString(3, indirizzo.tipoStrada().name());
            ps.setString(4, indirizzo.nomeStrada());
            ps.setString(5, indirizzo.civico());
            ps.setLong(6, indirizzo.comune().id());
            ps.setBoolean(7, luogo.attivo());
            ps.executeUpdate();
            luogo.assegnaId(Jdbc.chiaveGenerata(ps));
        }
    }

    public void disattiva(Connection c, Luogo luogo) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE luogo SET attivo = ? WHERE id = ?")) {
            ps.setBoolean(1, false);
            ps.setLong(2, luogo.id());
            Jdbc.aggiornaUna(ps, "disattivazione luogo");
        }
    }

    static <T> T richiesto(Map<Long, T> mappa, long id, String cosa) throws SQLException {
        T valore = mappa.get(id);
        if (valore == null) {
            throw new SQLException("riferimento a " + cosa + " inesistente: id " + id);
        }
        return valore;
    }
}
