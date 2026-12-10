package it.unibs.ingsw.visite.io;

import it.unibs.ingsw.visite.model.DatiTipoVisita;
import it.unibs.ingsw.visite.model.EccezioneDominio;
import it.unibs.ingsw.visite.model.Periodo;
import it.unibs.ingsw.visite.model.TipoStrada;
import it.unibs.ingsw.visite.service.DatiIniziali;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;
import java.time.MonthDay;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.xml.sax.ErrorHandler;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;

/**
 * Legge il corpo dati iniziale da un file XML (formato documentato nel README e nel file dimostrativo
 * {@code src/main/resources/demo/corpo-dati.xml}).
 * <p>
 * Il parser è configurato in modo sicuro: niente DTD né entità esterne (difesa da XXE).
 * Gli errori indicano il percorso dell'elemento non valido, ad esempio
 * {@code luogo[Castello di Brescia]/tipoVisita[Mura e torri]/orario@inizio}.
 */
public final class ImportatoreXml {

    public static final String RISORSA_DEMO = "/demo/corpo-dati.xml";

    private static final DateTimeFormatter ORA = DateTimeFormatter.ofPattern("H:mm");
    private static final DateTimeFormatter GIORNO_MESE = DateTimeFormatter.ofPattern("d/M");

    public DatiIniziali leggi(Path file) {
        if (!Files.isRegularFile(file)) {
            throw new EccezioneDominio("err.import.file_non_trovato", file.toAbsolutePath().normalize());
        }
        try (InputStream in = Files.newInputStream(file)) {
            return leggi(in);
        } catch (IOException e) {
            throw new EccezioneDominio("err.import.lettura", file, e.getMessage());
        }
    }

    /** Corpo dati dimostrativo incluso nell'applicazione (luoghi reali della provincia di Brescia). */
    public DatiIniziali datiDimostrativi() {
        try (InputStream in = ImportatoreXml.class.getResourceAsStream(RISORSA_DEMO)) {
            if (in == null) {
                throw new IllegalStateException("risorsa mancante: " + RISORSA_DEMO);
            }
            return leggi(in);
        } catch (IOException e) {
            throw new EccezioneDominio("err.import.lettura", RISORSA_DEMO, e.getMessage());
        }
    }

    public DatiIniziali leggi(InputStream in) {
        Element radice = analizza(in).getDocumentElement();
        if (!"corpoDati".equals(radice.getTagName())) {
            throw new EccezioneDominio("err.import.radice", radice.getTagName());
        }
        Element ambito = figlio(radice, "ambitoTerritoriale", "corpoDati");
        String provincia = attributo(ambito, "provincia", "ambitoTerritoriale");
        List<DatiIniziali.Comune> comuni = new ArrayList<>();
        for (Element comune : figli(ambito, "comune")) {
            String percorso = "ambitoTerritoriale/comune";
            comuni.add(new DatiIniziali.Comune(attributo(comune, "nome", percorso), attributo(comune, "cap", percorso)));
        }
        int maxPersone = intero(testo(figlio(radice, "maxPersonePerIscrizione", "corpoDati")),
                "maxPersonePerIscrizione");
        List<DatiIniziali.Luogo> luoghi = new ArrayList<>();
        for (Element luogo : figli(figlio(radice, "luoghi", "corpoDati"), "luogo")) {
            luoghi.add(luogo(luogo));
        }
        return new DatiIniziali(provincia, comuni, maxPersone, luoghi);
    }

    private DatiIniziali.Luogo luogo(Element e) {
        String nome = attributo(e, "nome", "luogo");
        String percorso = "luogo[" + nome + "]";
        Element indirizzo = figlio(e, "indirizzo", percorso);
        String pIndirizzo = percorso + "/indirizzo";
        String tipo = attributo(indirizzo, "tipo", pIndirizzo);
        TipoStrada tipoStrada = TipoStrada.da(tipo)
                .orElseThrow(() -> new EccezioneDominio("err.import.valore", pIndirizzo + "@tipo", tipo));
        List<DatiIniziali.TipoVisita> tipi = new ArrayList<>();
        for (Element t : figli(e, "tipoVisita")) {
            tipi.add(tipoVisita(t, percorso));
        }
        return new DatiIniziali.Luogo(nome, testo(figlio(e, "descrizione", percorso)), tipoStrada,
                attributo(indirizzo, "strada", pIndirizzo), indirizzo.getAttribute("civico"),
                attributo(indirizzo, "comune", pIndirizzo), tipi);
    }

    private DatiIniziali.TipoVisita tipoVisita(Element e, String percorsoLuogo) {
        String titolo = attributo(e, "titolo", percorsoLuogo + "/tipoVisita");
        String p = percorsoLuogo + "/tipoVisita[" + titolo + "]";

        Periodo periodo = Periodo.TUTTO_L_ANNO;
        Optional<Element> periodoEl = figlioFacoltativo(e, "periodo");
        if (periodoEl.isPresent()) {
            periodo = new Periodo(giornoMese(attributo(periodoEl.get(), "dal", p + "/periodo"), p + "/periodo@dal"),
                    giornoMese(attributo(periodoEl.get(), "al", p + "/periodo"), p + "/periodo@al"));
        }
        Element orario = figlio(e, "orario", p);
        LocalTime inizio = ora(attributo(orario, "inizio", p + "/orario"), p + "/orario@inizio");
        int durata = intero(attributo(orario, "durata", p + "/orario"), p + "/orario@durata");
        Element partecipanti = figlio(e, "partecipanti", p);
        int min = intero(attributo(partecipanti, "min", p + "/partecipanti"), p + "/partecipanti@min");
        int max = intero(attributo(partecipanti, "max", p + "/partecipanti"), p + "/partecipanti@max");
        boolean biglietto = figlioFacoltativo(e, "biglietto")
                .map(b -> booleano(testo(b), p + "/biglietto"))
                .orElse(false);

        List<DatiIniziali.Volontario> volontari = new ArrayList<>();
        for (Element v : figli(figlio(e, "volontari", p), "volontario")) {
            String password = v.getAttribute("password");
            volontari.add(new DatiIniziali.Volontario(attributo(v, "username", p + "/volontari/volontario"),
                    password.isBlank() ? null : password));
        }
        try {
            DatiTipoVisita dati = new DatiTipoVisita(titolo, testo(figlio(e, "descrizione", p)),
                    testo(figlio(e, "puntoIncontro", p)), periodo,
                    GiorniSettimana.analizza(testo(figlio(e, "giorni", p))),
                    inizio, durata, biglietto, min, max);
            return new DatiIniziali.TipoVisita(dati, volontari);
        } catch (EccezioneDominio errore) {
            throw new EccezioneDominio("err.import.nel_tipo", titolo, errore);
        }
    }

    // ------------------------------------------------------------------ DOM

    private static Document analizza(InputStream in) {
        try {
            DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
            f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            f.setFeature("http://xml.org/sax/features/external-general-entities", false);
            f.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            f.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            f.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            f.setXIncludeAware(false);
            f.setExpandEntityReferences(false);
            f.setIgnoringComments(true);
            DocumentBuilder builder = f.newDocumentBuilder();
            builder.setErrorHandler(new ErrorHandler() {
                @Override
                public void warning(SAXParseException e) {
                    // gli avvisi non impediscono la lettura
                }

                @Override
                public void error(SAXParseException e) throws SAXException {
                    throw e;
                }

                @Override
                public void fatalError(SAXParseException e) throws SAXException {
                    throw e;
                }
            });
            return builder.parse(in);
        } catch (SAXParseException e) {
            throw new EccezioneDominio("err.import.xml_riga", e.getLineNumber(), e.getMessage());
        } catch (SAXException | ParserConfigurationException e) {
            throw new EccezioneDominio("err.import.xml", e.getMessage());
        } catch (IOException e) {
            throw new EccezioneDominio("err.import.lettura", "XML", e.getMessage());
        }
    }

    private static List<Element> figli(Element padre, String nome) {
        List<Element> risultato = new ArrayList<>();
        for (Node n = padre.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n instanceof Element el && el.getTagName().equals(nome)) {
                risultato.add(el);
            }
        }
        return risultato;
    }

    private static Optional<Element> figlioFacoltativo(Element padre, String nome) {
        return figli(padre, nome).stream().findFirst();
    }

    private static Element figlio(Element padre, String nome, String percorso) {
        return figlioFacoltativo(padre, nome)
                .orElseThrow(() -> new EccezioneDominio("err.import.elemento_mancante", percorso + "/" + nome));
    }

    private static String attributo(Element e, String nome, String percorso) {
        String valore = e.getAttribute(nome).strip();
        if (valore.isEmpty()) {
            throw new EccezioneDominio("err.import.attributo_mancante", nome, percorso);
        }
        return valore;
    }

    private static String testo(Element e) {
        return e.getTextContent().strip();
    }

    private static int intero(String valore, String percorso) {
        try {
            return Integer.parseInt(valore.strip());
        } catch (NumberFormatException ex) {
            throw new EccezioneDominio("err.import.valore", percorso, valore);
        }
    }

    private static LocalTime ora(String valore, String percorso) {
        try {
            return LocalTime.parse(valore.strip().replace('.', ':'), ORA);
        } catch (DateTimeParseException ex) {
            throw new EccezioneDominio("err.import.valore", percorso, valore);
        }
    }

    private static MonthDay giornoMese(String valore, String percorso) {
        try {
            return MonthDay.parse(valore.strip().replace('-', '/').replace('.', '/'), GIORNO_MESE);
        } catch (DateTimeParseException ex) {
            throw new EccezioneDominio("err.import.valore", percorso, valore);
        }
    }

    private static boolean booleano(String valore, String percorso) {
        return switch (valore.strip().toLowerCase(Locale.ROOT)) {
            case "si", "sì", "yes", "true", "1" -> true;
            case "no", "false", "0" -> false;
            default -> throw new EccezioneDominio("err.import.valore", percorso, valore);
        };
    }
}
