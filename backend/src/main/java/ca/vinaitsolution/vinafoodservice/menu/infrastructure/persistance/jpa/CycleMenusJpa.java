package ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Entité JPA de {@code menu.cycle_menus} (ADR 0009), avec ses journées d'exception en collection d'éléments. La clé primaire en
 * base reste {@code (locataire_id, id)} ; l'entité est identifiée par {@code id} et les requêtes filtrent {@code locataireId}.
 */
@Entity
@Table(schema = "menu", name = "cycle_menus")
public class CycleMenusJpa {

    @Id
    private UUID id;

    @Column(name = "locataire_id", nullable = false, updatable = false)
    private UUID locataireId;

    @Column(name = "site_id", nullable = false, updatable = false)
    private UUID siteId;

    @Column(nullable = false, updatable = false)
    private String nom;

    @Column(name = "duree_jours", nullable = false, updatable = false)
    private int dureeJours;

    @Column(nullable = false, updatable = false)
    private LocalDate debut;

    @Column(nullable = false)
    private String etat;

    @ElementCollection
    @CollectionTable(schema = "menu", name = "journee_exception", joinColumns = @JoinColumn(name = "cycle_id"))
    private Set<JourneeExceptionJpa> exceptions = new HashSet<>();

    protected CycleMenusJpa() {
    }

    /** Identifiants du cycle, de son tenant et de son site. */
    public record Identite(UUID id, UUID locataireId, UUID siteId) {
    }

    /** Nom, durée, premier jour et état. */
    public record Description(String nom, int dureeJours, LocalDate debut, String etat) {
    }

    public CycleMenusJpa(Identite identite, Description description, Set<JourneeExceptionJpa> exceptions) {
        this.id = identite.id();
        this.locataireId = identite.locataireId();
        this.siteId = identite.siteId();
        this.nom = description.nom();
        this.dureeJours = description.dureeJours();
        this.debut = description.debut();
        this.etat = description.etat();
        this.exceptions = new HashSet<>(exceptions);
    }

    public UUID id() {
        return id;
    }

    public UUID locataireId() {
        return locataireId;
    }

    public UUID siteId() {
        return siteId;
    }

    public String nom() {
        return nom;
    }

    public int dureeJours() {
        return dureeJours;
    }

    public LocalDate debut() {
        return debut;
    }

    public String etat() {
        return etat;
    }

    public Set<JourneeExceptionJpa> exceptions() {
        return exceptions;
    }
}
