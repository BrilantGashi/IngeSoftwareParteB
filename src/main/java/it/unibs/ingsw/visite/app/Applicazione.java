package it.unibs.ingsw.visite.app;

import it.unibs.ingsw.visite.controller.Contesto;
import it.unibs.ingsw.visite.controller.ControllerApplicazione;
import it.unibs.ingsw.visite.i18n.Lingua;
import it.unibs.ingsw.visite.i18n.Messaggi;
import it.unibs.ingsw.visite.io.ImportatoreXml;
import it.unibs.ingsw.visite.model.Localizzabile;
import it.unibs.ingsw.visite.model.Sistema;
import it.unibs.ingsw.visite.persistence.Database;
import it.unibs.ingsw.visite.persistence.Persistenza;
import it.unibs.ingsw.visite.service.CifratorePassword;
import it.unibs.ingsw.visite.service.ScenarioDemo;
import it.unibs.ingsw.visite.service.Servizi;
import it.unibs.ingsw.visite.view.VistaAccesso;
import it.unibs.ingsw.visite.view.console.AmbienteTerminale;
import it.unibs.ingsw.visite.view.console.Console;
import it.unibs.ingsw.visite.view.console.FineInputException;
import it.unibs.ingsw.visite.view.console.Simboli;
import it.unibs.ingsw.visite.view.console.Stile;
import it.unibs.ingsw.visite.view.console.Terminale;
import it.unibs.ingsw.visite.view.console.TerminaleDiSistema;

import java.nio.charset.Charset;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/**
 * Composition root: legge la configurazione, prepara terminale, lingua, database e servizi,
 * poi passa il controllo al {@link ControllerApplicazione}. È l'unico punto in cui gli strati
 * vengono collegati tra loro.
 */
public final class Applicazione {

    /** Codici di uscita del processo. */
    public static final int OK = 0;
    public static final int ERRORE = 1;
    public static final int ERRORE_CONFIGURAZIONE = 2;

    private final Map<String, String> ambiente;
    private final Function<Charset, Terminale> terminale;
    private final CifratorePassword cifratore;

    /** Applicazione reale: terminale di sistema e variabili d'ambiente del processo. */
    public Applicazione() {
        this(System.getenv(), TerminaleDiSistema::new, new CifratorePassword());
    }

    /** Per i test: ambiente, terminale e cifratore (più veloce) indicati dal chiamante. */
    public Applicazione(Map<String, String> ambiente, Function<Charset, Terminale> terminale, CifratorePassword cifratore) {
        this.ambiente = Objects.requireNonNull(ambiente, "ambiente");
        this.terminale = Objects.requireNonNull(terminale, "terminale");
        this.cifratore = Objects.requireNonNull(cifratore, "cifratore");
    }

    /** @return il codice di uscita del processo */
    public int esegui(String[] argomenti) {
        Configurazione configurazione;
        try {
            configurazione = Configurazione.leggi(argomenti, ambiente);
        } catch (EccezioneConfigurazione e) {
            Lingua lingua = Lingua.da(ambiente.get("VISITE_LANG")).orElse(Lingua.predefinita());
            Console console = console(lingua, null, false);
            console.errore(console.msg().t(e));
            console.nota(console.msg().t("cli.vedi_aiuto"));
            return ERRORE_CONFIGURAZIONE;
        }
        Console console = console(configurazione.lingua().orElse(Lingua.predefinita()),
                configurazione.colori().orElse(null), configurazione.ascii());
        return switch (configurazione.comando()) {
            case AIUTO -> {
                console.riga();
                console.msg().t("cli.uso", Versione.corrente(), Configurazione.FILE_PREDEFINITO).lines().forEach(console::scrivi);
                console.riga();
                yield OK;
            }
            case VERSIONE -> {
                console.scrivi("visite-guidate " + Versione.corrente());
                yield OK;
            }
            case AVVIA -> avvia(configurazione, console);
        };
    }

    private int avvia(Configurazione configurazione, Console console) {
        VistaAccesso vista = new VistaAccesso(console);
        try {
            vista.insegna();
            if (configurazione.lingua().isEmpty()) {
                console.msg().imposta(vista.scegliLingua());
            }
            Clock orologio = configurazione.oggi().map(Applicazione::orologioAl).orElseGet(Clock::systemDefaultZone);
            Database database = new Database(configurazione.dbUrl(), configurazione.dbUtente(), configurazione.dbPassword());
            vista.benvenuto(Versione.corrente(), database.descrizione(), LocalDate.now(orologio));

            Persistenza persistenza = new Persistenza(database);
            persistenza.prepara();
            Sistema sistema = persistenza.carica();
            Servizi servizi = Servizi.crea(sistema, persistenza, cifratore, orologio);
            servizi.accesso().creaConfiguratoreIniziale(configurazione.demo());

            boolean scenarioDemo = configurazione.demo() && !sistema.configurato();
            if (scenarioDemo) {
                vista.preparazioneDemo();
                new ScenarioDemo(servizi).popola(new ImportatoreXml().datiDimostrativi());
            }
            if (servizi.ciclo().riallineaCiclo()) {
                vista.cicloRiallineato(sistema.ciclo());
            }
            vista.statiAggiornati(servizi.ciclo().aggiornaStatiAutomatici());

            new ControllerApplicazione(new Contesto(console, servizi, configurazione.debug()), scenarioDemo).avvia();
            return OK;
        } catch (FineInputException e) {
            // input terminato (Ctrl+D o fine del file rediretto): si esce come con "Esci"
            console.riga();
            vista.arrivederci();
            return OK;
        } catch (RuntimeException e) {
            if (e instanceof Localizzabile localizzabile) {
                vista.errore(localizzabile);
            } else {
                vista.erroreInatteso(e);
            }
            if (configurazione.debug()) {
                e.printStackTrace();
            }
            return ERRORE;
        }
    }

    /** Orologio spostato al giorno indicato: la data è fissata, l'ora continua a scorrere. */
    static Clock orologioAl(LocalDate oggi) {
        Clock sistema = Clock.systemDefaultZone();
        Duration scarto = Duration.between(LocalDate.now(sistema).atStartOfDay(), oggi.atStartOfDay());
        return Clock.offset(sistema, scarto);
    }

    /** @param colori {@code null} per decidere in base al terminale */
    private Console console(Lingua lingua, Boolean colori, boolean ascii) {
        Charset charset = AmbienteTerminale.charsetUscita();
        boolean unicode = !ascii && AmbienteTerminale.supportaUnicode(charset);
        boolean conColori = colori != null ? colori : AmbienteTerminale.interattivo()
                && AmbienteTerminale.supportaColori(ambiente);
        return new Console(terminale.apply(charset), new Stile(conColori), unicode ? Simboli.UNICODE : Simboli.ASCII,
                new Messaggi(lingua), AmbienteTerminale.larghezza(ambiente));
    }
}
