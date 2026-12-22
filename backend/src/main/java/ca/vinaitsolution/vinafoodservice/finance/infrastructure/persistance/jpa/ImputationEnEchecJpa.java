package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Entité JPA de {@code finance.imputation_en_echec} (ADR 0189) : fait budgétaire en échec, un seul par source et fait
 * (ADR 0169) ; seul le suivi s'écrit ensuite, limité aux colonnes accordées. Chargée seulement par la réservation des essais dus,
 * en {@code PESSIMISTIC_WRITE} avec saut des lignes tenues, puis détachée ; jamais modifiée en session : écrite par des
 * instructions HQL. Pas {@code @Immutable} : le suivi s'écrit par des instructions {@code update} HQL, que Hibernate refuse ou
 * signale sur une entité immuable ({@code hibernate.query.immutable_entity_update_query_handling_mode}).
 */
@Entity
@Table(schema = "finance", name = "imputation_en_echec")
@IdClass(ImputationEnEchecJpa.Cle.class)
public class ImputationEnEchecJpa {

    @Id
    private UUID locataireId;

    @Id
    private UUID id;

    private String genre;

    private String source;

    private UUID faitId;

    private UUID commandeId;

    private String reference;

    private LocalDate dateEffet;

    private String devise;

    private String etat;

    private int essais;

    private Instant prochainEssai;

    private String dernierCode;

    private Instant consigneeLe;

    private Instant repriseLe;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    protected ImputationEnEchecJpa() {
    }

    public UUID id() {
        return id;
    }

    public String genre() {
        return genre;
    }

    public String source() {
        return source;
    }

    public UUID faitId() {
        return faitId;
    }

    public UUID commandeId() {
        return commandeId;
    }

    public String reference() {
        return reference;
    }

    public LocalDate dateEffet() {
        return dateEffet;
    }

    public String devise() {
        return devise;
    }

    public String etat() {
        return etat;
    }

    public int essais() {
        return essais;
    }

    public String dernierCode() {
        return dernierCode;
    }

    public Instant consigneeLe() {
        return consigneeLe;
    }

    public Instant repriseLe() {
        return repriseLe;
    }
}
