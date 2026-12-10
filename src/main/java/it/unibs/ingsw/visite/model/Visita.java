package it.unibs.ingsw.visite.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Visita di un certo tipo in una certa data, guidata da un volontario.
 * Aggrega le iscrizioni ed è l'Information Expert su posti liberi e stato.
 * <p>
 * Le operazioni che modificano la visita sono divise in due passi, così che il servizio possa
 * prima salvare su database e poi aggiornare la memoria: {@code nuovaIscrizione}/{@code registra},
 * {@code verificaDisdetta}/{@code rimuovi}, {@code statoAllaChiusura}/{@code cambiaStato}.
 */
public final class Visita extends Entita {

    private final TipoVisita tipo;
    private final LocalDate data;
    private final Volontario guida;
    private StatoVisita stato;
    private final List<Iscrizione> iscrizioni = new ArrayList<>();

    public Visita(long id, TipoVisita tipo, LocalDate data, Volontario guida, StatoVisita stato) {
        super(id);
        this.tipo = Objects.requireNonNull(tipo, "tipo");
        this.data = Objects.requireNonNull(data, "data");
        this.guida = Objects.requireNonNull(guida, "guida");
        this.stato = Objects.requireNonNull(stato, "stato");
    }

    public TipoVisita tipo() {
        return tipo;
    }

    public Luogo luogo() {
        return tipo.luogo();
    }

    public LocalDate data() {
        return data;
    }

    public Volontario guida() {
        return guida;
    }

    public StatoVisita stato() {
        return stato;
    }

    public List<Iscrizione> iscrizioni() {
        return Collections.unmodifiableList(iscrizioni);
    }

    /** Numero totale di persone iscritte. */
    public int iscritti() {
        return iscrizioni.stream().mapToInt(Iscrizione::numeroPersone).sum();
    }

    public int postiLiberi() {
        return tipo.maxPartecipanti() - iscritti();
    }

    public Optional<Iscrizione> iscrizioneDi(Fruitore fruitore) {
        return iscrizioni.stream().filter(i -> i.fruitore() == fruitore).findFirst();
    }

    /** Vero se un fruitore può ancora iscriversi (stato PROPOSTA e data futura). */
    public boolean prenotabile(LocalDate oggi) {
        return stato == StatoVisita.PROPOSTA && data.isAfter(oggi);
    }

    // ------------------------------------------------------------------ iscrizioni

    /**
     * Prepara una nuova iscrizione verificando tutte le regole, senza modificare la visita.
     *
     * @throws EccezioneDominio se l'iscrizione non è ammessa
     */
    public Iscrizione nuovaIscrizione(String codice, Fruitore fruitore, int persone,
                                      int maxPersonePerIscrizione, LocalDate oggi) {
        Objects.requireNonNull(fruitore, "fruitore");
        if (stato == StatoVisita.COMPLETA) {
            throw new EccezioneDominio("err.iscrizione.visita_completa");
        }
        if (stato != StatoVisita.PROPOSTA) {
            throw new EccezioneDominio("err.iscrizione.visita_non_prenotabile", stato);
        }
        if (!data.isAfter(oggi)) {
            throw new EccezioneDominio("err.iscrizione.troppo_tardi");
        }
        if (iscrizioneDi(fruitore).isPresent()) {
            throw new EccezioneDominio("err.iscrizione.gia_iscritto");
        }
        if (persone < 1 || persone > maxPersonePerIscrizione) {
            throw new EccezioneDominio("err.iscrizione.persone_fuori_limite", maxPersonePerIscrizione);
        }
        if (persone > postiLiberi()) {
            throw new EccezioneDominio("err.iscrizione.posti_insufficienti", postiLiberi());
        }
        return new Iscrizione(0, codice, this, fruitore, persone);
    }

    /** Stato che la visita avrà dopo aver registrato l'iscrizione. */
    public StatoVisita statoDopoIscrizione(Iscrizione iscrizione) {
        return iscrizione.numeroPersone() == postiLiberi() ? StatoVisita.COMPLETA : stato;
    }

    /**
     * Registra un'iscrizione creata con {@link #nuovaIscrizione}; se i posti finiscono la visita diventa COMPLETA.
     *
     * @pre iscrizione.visita() == this &amp;&amp; iscrizione.numeroPersone() &lt;= postiLiberi()
     */
    public void registra(Iscrizione iscrizione) {
        verificaAppartenenza(iscrizione);
        if (iscrizioni.contains(iscrizione) || iscrizione.numeroPersone() > postiLiberi()) {
            throw new IllegalStateException("iscrizione non registrabile: " + iscrizione);
        }
        StatoVisita atteso = statoDopoIscrizione(iscrizione);
        iscrizioni.add(iscrizione);
        stato = atteso;
        assert invariante();
    }

    /** Usato solo nel caricamento da database: aggiunge l'iscrizione senza toccare lo stato salvato. */
    public void caricaIscrizione(Iscrizione iscrizione) {
        verificaAppartenenza(iscrizione);
        iscrizioni.add(iscrizione);
    }

    /** @throws EccezioneDominio se l'iscrizione non può più essere disdetta */
    public void verificaDisdetta(Iscrizione iscrizione, LocalDate oggi) {
        verificaAppartenenza(iscrizione);
        if (!stato.aperta()) {
            throw new EccezioneDominio("err.disdetta.non_consentita", stato);
        }
        if (!data.isAfter(oggi)) {
            throw new EccezioneDominio("err.disdetta.troppo_tardi");
        }
    }

    /** Stato dopo la disdetta: una visita completa torna proposta perché si libera almeno un posto. */
    public StatoVisita statoDopoDisdetta() {
        return stato == StatoVisita.COMPLETA ? StatoVisita.PROPOSTA : stato;
    }

    /** @pre iscrizioni().contains(iscrizione) */
    public void rimuovi(Iscrizione iscrizione) {
        if (!iscrizioni.remove(iscrizione)) {
            throw new IllegalArgumentException("iscrizione non presente: " + iscrizione);
        }
        stato = statoDopoDisdetta();
        assert invariante();
    }

    // ------------------------------------------------------------------ stato

    /** Esito della chiusura delle iscrizioni: confermata se è stato raggiunto il numero minimo di iscritti. */
    public StatoVisita statoAllaChiusura() {
        if (!stato.aperta()) {
            return stato;
        }
        return iscritti() >= tipo.minPartecipanti() ? StatoVisita.CONFERMATA : StatoVisita.CANCELLATA;
    }

    /**
     * Stato che la visita deve avere nella data indicata: le iscrizioni si chiudono comunque il giorno
     * della visita e una visita confermata, a data passata, diventa effettuata (archivio storico).
     */
    public StatoVisita statoAl(LocalDate oggi) {
        StatoVisita s = stato;
        if (s.aperta() && !data.isAfter(oggi)) {
            s = statoAllaChiusura();
        }
        if (s == StatoVisita.CONFERMATA && data.isBefore(oggi)) {
            s = StatoVisita.EFFETTUATA;
        }
        return s;
    }

    /** @pre stato().puoEvolvereIn(nuovo) || stato() == nuovo */
    public void cambiaStato(StatoVisita nuovo) {
        Objects.requireNonNull(nuovo, "nuovo");
        if (nuovo != stato && !stato.puoEvolvereIn(nuovo)) {
            throw new IllegalStateException("transizione non ammessa: " + stato + " -> " + nuovo);
        }
        stato = nuovo;
    }

    private void verificaAppartenenza(Iscrizione iscrizione) {
        if (iscrizione.visita() != this) {
            throw new IllegalArgumentException("l'iscrizione appartiene a un'altra visita");
        }
    }

    /** Invariante di classe: capienza rispettata e stato COMPLETA solo se non ci sono posti liberi. */
    private boolean invariante() {
        boolean capienza = iscritti() <= tipo.maxPartecipanti();
        boolean completa = stato != StatoVisita.COMPLETA || postiLiberi() == 0;
        boolean proposta = stato != StatoVisita.PROPOSTA || postiLiberi() > 0;
        return capienza && completa && proposta;
    }

    @Override
    public String toString() {
        return tipo.titolo() + " @ " + data;
    }
}
