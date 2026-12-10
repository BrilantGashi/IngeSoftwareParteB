package it.unibs.ingsw.visite.persistence;

import it.unibs.ingsw.visite.model.StatoVisita;
import it.unibs.ingsw.visite.model.TipoVisita;
import it.unibs.ingsw.visite.model.Visita;
import it.unibs.ingsw.visite.model.Volontario;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** DAO delle visite. */
public final class VisitaDao {

    public List<Visita> caricaTutte(Connection c, Map<Long, TipoVisita> tipi, Map<Long, Volontario> volontari)
            throws SQLException {
        List<Visita> visite = new ArrayList<>();
        String sql = "SELECT id, tipo_visita_id, data, volontario_id, stato FROM visita ORDER BY data, id";
        try (PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                visite.add(new Visita(
                        rs.getLong("id"),
                        LuogoDao.richiesto(tipi, rs.getLong("tipo_visita_id"), "tipo di visita"),
                        rs.getObject("data", LocalDate.class),
                        LuogoDao.richiesto(volontari, rs.getLong("volontario_id"), "volontario"),
                        StatoVisita.valueOf(rs.getString("stato"))));
            }
        }
        return visite;
    }

    public void inserisci(Connection c, Visita visita) throws SQLException {
        String sql = "INSERT INTO visita (tipo_visita_id, data, volontario_id, stato) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, visita.tipo().id());
            ps.setObject(2, visita.data());
            ps.setLong(3, visita.guida().id());
            ps.setString(4, visita.stato().name());
            ps.executeUpdate();
            visita.assegnaId(Jdbc.chiaveGenerata(ps));
        }
    }

    public void aggiornaStato(Connection c, Visita visita, StatoVisita stato) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE visita SET stato = ? WHERE id = ?")) {
            ps.setString(1, stato.name());
            ps.setLong(2, visita.id());
            Jdbc.aggiornaUna(ps, "aggiornamento stato visita");
        }
    }
}
