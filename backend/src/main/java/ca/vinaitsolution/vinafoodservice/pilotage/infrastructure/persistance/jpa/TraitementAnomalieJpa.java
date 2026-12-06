package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import org.springframework.data.domain.Persistable;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/** Entité JPA de {@code pilotage.traitement_anomalie} (ADR 0009), en ajout seul : un traitement n'est jamais modifié. */
@Entity
@Table(schema = "pilotage", name = "traitement_anomalie")
@IdClass(TraitementAnomalieJpa.Cle.class)
public class TraitementAnomalieJpa implements Persistable<TraitementAnomalieJpa.Cle> {

    @Id
    private UUID locataireId;

    @Id
    private UUID id;

    private String cle;

    private UUID siteId;

    private String decision;

    private String motif;

    private String traitePar;

    private Instant traiteLe;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    /** Anomalie traitée : clé, site, décision et motif (nul si aucun). */
    public record Decision(String cle, UUID siteId, String decision, String motif) {
    }

    /** Auteur (sujet) et instant. */
    public record Trace(String par, Instant le) {
    }

    protected TraitementAnomalieJpa() {
    }

    public TraitementAnomalieJpa(Cle identite, Decision decision, Trace trace) {
        this.locataireId = identite.locataireId();
        this.id = identite.id();
        this.cle = decision.cle();
        this.siteId = decision.siteId();
        this.decision = decision.decision();
        this.motif = decision.motif();
        this.traitePar = trace.par();
        this.traiteLe = trace.le();
    }

    public String cle() {
        return cle;
    }

    public String decision() {
        return decision;
    }

    @Override
    public Cle getId() {
        return new Cle(locataireId, id);
    }

    /** Toujours une insertion : la table est en ajout seul (aucun UPDATE accordé). */
    @Override
    public boolean isNew() {
        return true;
    }
}
