package it.unibs.ingsw.visite.model;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Tipo di visita che si svolge in un luogo e può essere guidato da uno o più volontari.
 * Information Expert per "in quali giorni posso essere programmato?".
 */
public final class TipoVisita extends Entita {

    private final Luogo luogo;
    private final DatiTipoVisita dati;
    private final Set<Volontario> volontari = new LinkedHashSet<>();
    private boolean attivo;

    public TipoVisita(long id, Luogo luogo, DatiTipoVisita dati, boolean attivo) {
        super(id);
        this.luogo = Objects.requireNonNull(luogo, "luogo");
        this.dati = Objects.requireNonNull(dati, "dati");
        this.attivo = attivo;
    }

    public Luogo luogo() {
        return luogo;
    }

    public DatiTipoVisita dati() {
        return dati;
    }

    public String titolo() {
        return dati.titolo();
    }

    public String descrizione() {
        return dati.descrizione();
    }

    public String puntoIncontro() {
        return dati.puntoIncontro();
    }

    public Periodo periodo() {
        return dati.periodo();
    }

    public Set<DayOfWeek> giorni() {
        return dati.giorni();
    }

    public LocalTime oraInizio() {
        return dati.oraInizio();
    }

    public LocalTime oraFine() {
        return dati.oraFine();
    }

    public int durataMinuti() {
        return dati.durataMinuti();
    }

    public boolean bigliettoNecessario() {
        return dati.bigliettoNecessario();
    }

    public int minPartecipanti() {
        return dati.minPartecipanti();
    }

    public int maxPartecipanti() {
        return dati.maxPartecipanti();
    }

    public boolean attivo() {
        return attivo;
    }

    /** @return tutti i volontari associati (anche disattivati), in ordine di username */
    public List<Volontario> volontari() {
        return volontari.stream().sorted(Comparator.comparing(Volontario::username)).toList();
    }

    public List<Volontario> volontariAttivi() {
        return volontari().stream().filter(Volontario::attivo).toList();
    }

    public boolean haVolontario(Volontario volontario) {
        return volontari.contains(volontario);
    }

    /** @post haVolontario(volontario) */
    public void associaVolontario(Volontario volontario) {
        Objects.requireNonNull(volontario, "volontario");
        if (!volontari.add(volontario)) {
            throw new EccezioneDominio("err.tipo.volontario_gia_associato", volontario.username(), titolo());
        }
        assert haVolontario(volontario);
    }

    /** Vero se il tipo è attivo e la data cade nel suo periodo e in uno dei suoi giorni della settimana. */
    public boolean programmabileIl(LocalDate data) {
        return attivo && dati.periodo().contiene(data) && dati.giorni().contains(data.getDayOfWeek());
    }

    public boolean orarioSiSovrapponeA(TipoVisita altro) {
        return dati.orarioSiSovrapponeA(altro.dati);
    }

    /** Due tipi diversi dello stesso luogo non possono potenzialmente svolgersi in contemporanea. */
    public boolean entraInConflittoCon(TipoVisita altro) {
        return this != altro && luogo == altro.luogo && dati.potenzialmenteSovrappostaA(altro.dati);
    }

    public void disattiva() {
        attivo = false;
    }

    @Override
    public String toString() {
        return titolo();
    }
}
