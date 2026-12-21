package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.jpa;

import jakarta.persistence.Embeddable;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/** Entité JPA de {@code pilotage.canal_courriel_avis} (ADR 0009) : canal courriel des avis d'une personne (VF-59). */
@Entity
@Table(schema = "pilotage", name = "canal_courriel_avis")
@IdClass(CanalCourrielAvisJpa.Cle.class)
public class CanalCourrielAvisJpa {

    @Id
    private UUID locataireId;

    @Id
    private UUID id;

    private String destinataire;

    @Embedded
    private Consentement consentement;

    private Instant retireLe;

    @Embedded
    private Envois envois;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    /** Consentement en cours ; colonnes nulles sans consentement. */
    @Embeddable
    public record Consentement(Instant consentiLe, String langue, String finalite) {
    }

    /** Envois de la période ouverte au premier d'entre eux. */
    @Embeddable
    public record Envois(Instant periodeDebut, int envois) {
    }

    /** État écrit d'un canal : consentement, dernier retrait, envois de la période. */
    public record Etat(Consentement consentement, Instant retireLe, Envois envois) {
    }

    protected CanalCourrielAvisJpa() {
    }

    public CanalCourrielAvisJpa(Cle cle, String destinataire, Etat etat) {
        this.locataireId = cle.locataireId();
        this.id = cle.id();
        this.destinataire = destinataire;
        this.consentement = etat.consentement();
        this.retireLe = etat.retireLe();
        this.envois = etat.envois();
    }

    public UUID locataireId() {
        return locataireId;
    }

    public UUID id() {
        return id;
    }

    public String destinataire() {
        return destinataire;
    }

    public Consentement consentement() {
        return consentement;
    }

    public Instant retireLe() {
        return retireLe;
    }

    public Envois envois() {
        return envois;
    }
}
