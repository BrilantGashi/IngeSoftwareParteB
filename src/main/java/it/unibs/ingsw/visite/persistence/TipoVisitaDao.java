package it.unibs.ingsw.visite.persistence;

import it.unibs.ingsw.visite.model.DatiTipoVisita;
import it.unibs.ingsw.visite.model.Luogo;
import it.unibs.ingsw.visite.model.Periodo;
import it.unibs.ingsw.visite.model.TipoVisita;
import it.unibs.ingsw.visite.model.Volontario;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.MonthDay;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** DAO dei tipi di visita, con i giorni della settimana e i volontari associati. */
public final class TipoVisitaDao {

    public List<TipoVisita> caricaTutti(Connection c, Map<Long, Luogo> luoghi, Map<Long, Volontario> volontari)
            throws SQLException {
        Map<Long, Set<DayOfWeek>> giorni = caricaGiorni(c);
        Map<Long, TipoVisita> perId = new HashMap<>();
        List<TipoVisita> tipi = new ArrayList<>();
        String sql = "SELECT id, luogo_id, titolo, descrizione, punto_incontro, inizio_giorno, inizio_mese, "
                + "fine_giorno, fine_mese, ora_inizio, durata_minuti, biglietto, min_partecipanti, "
                + "max_partecipanti, attivo FROM tipo_visita ORDER BY id";
        try (PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                long id = rs.getLong("id");
                Periodo periodo = new Periodo(
                        MonthDay.of(rs.getInt("inizio_mese"), rs.getInt("inizio_giorno")),
                        MonthDay.of(rs.getInt("fine_mese"), rs.getInt("fine_giorno")));
                DatiTipoVisita dati = new DatiTipoVisita(
                        rs.getString("titolo"),
                        rs.getString("descrizione"),
                        rs.getString("punto_incontro"),
                        periodo,
                        giorni.getOrDefault(id, Set.of()),
                        rs.getObject("ora_inizio", LocalTime.class),
                        rs.getInt("durata_minuti"),
                        rs.getBoolean("biglietto"),
                        rs.getInt("min_partecipanti"),
                        rs.getInt("max_partecipanti"));
                Luogo luogo = LuogoDao.richiesto(luoghi, rs.getLong("luogo_id"), "luogo");
                TipoVisita tipo = new TipoVisita(id, luogo, dati, rs.getBoolean("attivo"));
                tipi.add(tipo);
                perId.put(id, tipo);
            }
        }
        String associazioni = "SELECT tipo_visita_id, volontario_id FROM tipo_visita_volontario "
                + "ORDER BY tipo_visita_id, volontario_id";
        try (PreparedStatement ps = c.prepareStatement(associazioni); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                TipoVisita tipo = LuogoDao.richiesto(perId, rs.getLong("tipo_visita_id"), "tipo di visita");
                tipo.associaVolontario(LuogoDao.richiesto(volontari, rs.getLong("volontario_id"), "volontario"));
            }
        }
        return tipi;
    }

    private static Map<Long, Set<DayOfWeek>> caricaGiorni(Connection c) throws SQLException {
        Map<Long, Set<DayOfWeek>> giorni = new HashMap<>();
        try (PreparedStatement ps = c.prepareStatement("SELECT tipo_visita_id, giorno FROM tipo_visita_giorno");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                giorni.computeIfAbsent(rs.getLong("tipo_visita_id"), k -> EnumSet.noneOf(DayOfWeek.class))
                        .add(DayOfWeek.valueOf(rs.getString("giorno")));
            }
        }
        return giorni;
    }

    /** Salva il tipo di visita con i suoi giorni e i volontari associati (che devono essere già salvati). */
    public void inserisci(Connection c, TipoVisita tipo) throws SQLException {
        String sql = "INSERT INTO tipo_visita (luogo_id, titolo, descrizione, punto_incontro, inizio_giorno, "
                + "inizio_mese, fine_giorno, fine_mese, ora_inizio, durata_minuti, biglietto, min_partecipanti, "
                + "max_partecipanti, attivo) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            DatiTipoVisita d = tipo.dati();
            ps.setLong(1, tipo.luogo().id());
            ps.setString(2, d.titolo());
            ps.setString(3, d.descrizione());
            ps.setString(4, d.puntoIncontro());
            ps.setInt(5, d.periodo().inizio().getDayOfMonth());
            ps.setInt(6, d.periodo().inizio().getMonthValue());
            ps.setInt(7, d.periodo().fine().getDayOfMonth());
            ps.setInt(8, d.periodo().fine().getMonthValue());
            ps.setObject(9, d.oraInizio());
            ps.setInt(10, d.durataMinuti());
            ps.setBoolean(11, d.bigliettoNecessario());
            ps.setInt(12, d.minPartecipanti());
            ps.setInt(13, d.maxPartecipanti());
            ps.setBoolean(14, tipo.attivo());
            ps.executeUpdate();
            tipo.assegnaId(Jdbc.chiaveGenerata(ps));
        }
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO tipo_visita_giorno (tipo_visita_id, giorno) VALUES (?, ?)")) {
            for (DayOfWeek giorno : tipo.giorni()) {
                ps.setLong(1, tipo.id());
                ps.setString(2, giorno.name());
                ps.executeUpdate();
            }
        }
        for (Volontario volontario : tipo.volontari()) {
            associaVolontario(c, tipo, volontario);
        }
    }

    public void associaVolontario(Connection c, TipoVisita tipo, Volontario volontario) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO tipo_visita_volontario (tipo_visita_id, volontario_id) VALUES (?, ?)")) {
            ps.setLong(1, tipo.id());
            ps.setLong(2, volontario.id());
            ps.executeUpdate();
        }
    }

    public void disattiva(Connection c, TipoVisita tipo) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE tipo_visita SET attivo = ? WHERE id = ?")) {
            ps.setBoolean(1, false);
            ps.setLong(2, tipo.id());
            Jdbc.aggiornaUna(ps, "disattivazione tipo di visita");
        }
    }
}
