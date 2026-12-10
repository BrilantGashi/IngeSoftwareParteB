package it.unibs.ingsw.visite.persistence;

import it.unibs.ingsw.visite.model.Comune;
import it.unibs.ingsw.visite.model.Entita;
import it.unibs.ingsw.visite.model.Fruitore;
import it.unibs.ingsw.visite.model.Luogo;
import it.unibs.ingsw.visite.model.Sistema;
import it.unibs.ingsw.visite.model.TipoVisita;
import it.unibs.ingsw.visite.model.Utente;
import it.unibs.ingsw.visite.model.Visita;
import it.unibs.ingsw.visite.model.Volontario;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Facciata dello strato di persistenza: raggruppa i DAO e sa caricare l'intero modello dal database.
 * I servizi la usano per salvare le modifiche in un'unica transazione tramite {@link Database#inTransazione}.
 */
public final class Persistenza {

    public static final String VERSIONE_SCHEMA = "1";

    private final Database database;
    private final UtenteDao utenti = new UtenteDao();
    private final AmbitoDao ambito = new AmbitoDao();
    private final LuogoDao luoghi = new LuogoDao();
    private final TipoVisitaDao tipi = new TipoVisitaDao();
    private final CalendarioDao calendario = new CalendarioDao();
    private final DisponibilitaDao disponibilita = new DisponibilitaDao();
    private final VisitaDao visite = new VisitaDao();
    private final IscrizioneDao iscrizioni = new IscrizioneDao();
    private final ParametroDao parametri = new ParametroDao();

    public Persistenza(Database database) {
        this.database = Objects.requireNonNull(database, "database");
    }

    public Database database() {
        return database;
    }

    public UtenteDao utenti() {
        return utenti;
    }

    public AmbitoDao ambito() {
        return ambito;
    }

    public LuogoDao luoghi() {
        return luoghi;
    }

    public TipoVisitaDao tipi() {
        return tipi;
    }

    public CalendarioDao calendario() {
        return calendario;
    }

    public DisponibilitaDao disponibilita() {
        return disponibilita;
    }

    public VisitaDao visite() {
        return visite;
    }

    public IscrizioneDao iscrizioni() {
        return iscrizioni;
    }

    public ParametroDao parametri() {
        return parametri;
    }

    /** Crea le tabelle mancanti e registra la versione dello schema. */
    public void prepara() {
        database.inizializzaSchema();
        database.inTransazione(c -> parametri.imposta(c, ParametroDao.VERSIONE_SCHEMA, VERSIONE_SCHEMA));
    }

    /** Carica dal database l'intero grafo degli oggetti del dominio. */
    public Sistema carica() {
        return database.leggi(this::carica);
    }

    private Sistema carica(Connection c) throws SQLException {
        Sistema sistema = new Sistema();

        List<Utente> tuttiGliUtenti = utenti.caricaTutti(c);
        tuttiGliUtenti.forEach(sistema.utenti()::aggiungi);
        Map<Long, Volontario> volontari = perId(sistema.utenti().volontari());
        Map<Long, Fruitore> fruitori = perId(sistema.utenti().fruitori());

        Map<Long, Comune> comuni = new HashMap<>();
        ambito.carica(c).ifPresent(a -> {
            sistema.corpoDati().impostaAmbito(a);
            comuni.putAll(perId(a.comuni()));
        });

        List<Luogo> tuttiILuoghi = luoghi.caricaTutti(c, comuni);
        tuttiILuoghi.forEach(sistema.corpoDati()::aggiungiLuogo);

        List<TipoVisita> tuttiITipi = tipi.caricaTutti(c, perId(tuttiILuoghi), volontari);
        tuttiITipi.forEach(sistema.corpoDati()::aggiungiTipo);

        calendario.carica(c).forEach(sistema.calendario()::aggiungi);
        disponibilita.caricaIn(c, volontari);

        List<Visita> tutteLeVisite = visite.caricaTutte(c, perId(tuttiITipi), volontari);
        sistema.archivio().aggiungiTutte(tutteLeVisite);
        iscrizioni.caricaIn(c, perId(tutteLeVisite), fruitori);

        Map<String, String> valori = parametri.caricaTutti(c);
        ParametroDao.ciclo(valori).ifPresent(sistema::impostaCiclo);
        ParametroDao.parametri(valori).ifPresent(sistema::impostaParametri);
        return sistema;
    }

    private static <T extends Entita> Map<Long, T> perId(Collection<T> entita) {
        Map<Long, T> mappa = new HashMap<>();
        for (T e : entita) {
            mappa.put(e.id(), e);
        }
        return mappa;
    }
}
