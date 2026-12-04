package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

/**
 * Entité JPA de {@code prevision.contingent} (ADR 0009). La clé primaire en base reste {@code (locataire_id, id)} ; l'entité est
 * identifiée par {@code id} et les requêtes dérivées filtrent explicitement {@code locataireId}.
 */
@Entity
@Table(schema = "prevision", name = "contingent")
public class ContingentJpa {

    @Id
    private UUID id;

    @Column(name = "locataire_id", nullable = false, updatable = false)
    private UUID locataireId;

    @Column(nullable = false)
    private String nom;

    @Column(nullable = false)
    private int effectif;

    protected ContingentJpa() {
    }

    public ContingentJpa(UUID id, UUID locataireId, String nom, int effectif) {
        this.id = id;
        this.locataireId = locataireId;
        this.nom = nom;
        this.effectif = effectif;
    }

    public UUID id() {
        return id;
    }

    public UUID locataireId() {
        return locataireId;
    }

    public String nom() {
        return nom;
    }

    public int effectif() {
        return effectif;
    }
}
