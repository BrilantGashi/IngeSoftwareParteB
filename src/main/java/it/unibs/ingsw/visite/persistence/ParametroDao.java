package it.unibs.ingsw.visite.persistence;

import it.unibs.ingsw.visite.model.CicloMensile;
import it.unibs.ingsw.visite.model.FaseCiclo;
import it.unibs.ingsw.visite.model.ParametriSistema;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * DAO dei parametri del sistema, salvati come coppie chiave/valore: stato del ciclo mensile,
 * numero massimo di persone per iscrizione, versione dello schema.
 */
public final class ParametroDao {

    static final String VERSIONE_SCHEMA = "schema.versione";
    static final String MESE_RIFERIMENTO = "ciclo.mese_riferimento";
    static final String FASE = "ciclo.fase";
    static final String MAX_PERSONE = "parametri.max_persone_iscrizione";

    public Map<String, String> caricaTutti(Connection c) throws SQLException {
        Map<String, String> valori = new HashMap<>();
        try (PreparedStatement ps = c.prepareStatement("SELECT chiave, valore FROM parametro");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                valori.put(rs.getString("chiave"), rs.getString("valore"));
            }
        }
        return valori;
    }

    /** Inserisce o aggiorna un parametro (senza sintassi specifiche del DBMS). */
    public void imposta(Connection c, String chiave, String valore) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE parametro SET valore = ? WHERE chiave = ?")) {
            ps.setString(1, valore);
            ps.setString(2, chiave);
            if (ps.executeUpdate() == 1) {
                return;
            }
        }
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO parametro (chiave, valore) VALUES (?, ?)")) {
            ps.setString(1, chiave);
            ps.setString(2, valore);
            ps.executeUpdate();
        }
    }

    public void salvaCiclo(Connection c, CicloMensile ciclo) throws SQLException {
        imposta(c, MESE_RIFERIMENTO, ciclo.meseRiferimento().toString());
        imposta(c, FASE, ciclo.fase().name());
    }

    public void salvaParametri(Connection c, ParametriSistema parametri) throws SQLException {
        imposta(c, MAX_PERSONE, Integer.toString(parametri.maxPersonePerIscrizione()));
    }

    static Optional<CicloMensile> ciclo(Map<String, String> valori) {
        String mese = valori.get(MESE_RIFERIMENTO);
        String fase = valori.get(FASE);
        if (mese == null || fase == null) {
            return Optional.empty();
        }
        return Optional.of(new CicloMensile(YearMonth.parse(mese), FaseCiclo.valueOf(fase)));
    }

    static Optional<ParametriSistema> parametri(Map<String, String> valori) {
        String max = valori.get(MAX_PERSONE);
        return max == null ? Optional.empty() : Optional.of(new ParametriSistema(Integer.parseInt(max)));
    }
}
