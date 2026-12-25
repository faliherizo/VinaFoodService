package ca.vinaitsolution.vinafoodservice.notification.infrastructure.persistance.jpa;

import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.ReferenceAvis;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Notification de la boîte d'envoi : clé (tenant, identifiant). */
@Entity
@Table(schema = "notification", name = "notification")
@IdClass(NotificationJpa.Cle.class)
public class NotificationJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    private UUID id;

    @Column(nullable = false)
    private String type;

    @Column(nullable = false)
    private String destinataire;

    @Column(nullable = false)
    private Instant preparee;

    /** Langue choisie par le destinataire (VF-59) ; nulle : courriel bilingue. */
    private String langue;

    /** Objet annoncé (une commande, VF-92) et son rang (numéro d'avenant) ; nuls pour un avis sans objet suivi. */
    @Column(name = "reference_id")
    private UUID referenceId;

    @Column(name = "reference_rang")
    private Short referenceRang;

    @Embedded
    private Suivi suivi;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    /** Statut, tentatives, motif du dernier échec, moment du dernier traitement. */
    @Embeddable
    public record Suivi(@Column(nullable = false) String statut, @Column(nullable = false) int tentatives, String motif, Instant traitee) {
    }

    /** Tenant, type et destinataire. */
    public record Entete(UUID locataireId, String type, String destinataire) {
    }

    protected NotificationJpa() {
    }

    public NotificationJpa(UUID id, Entete entete, Instant preparee, Suivi suivi) {
        this.id = id;
        this.locataireId = entete.locataireId();
        this.type = entete.type();
        this.destinataire = entete.destinataire();
        this.preparee = preparee;
        this.suivi = suivi;
    }

    public UUID id() {
        return id;
    }

    public UUID locataireId() {
        return locataireId;
    }

    public String type() {
        return type;
    }

    public String destinataire() {
        return destinataire;
    }

    public Instant preparee() {
        return preparee;
    }

    public String langue() {
        return langue;
    }

    /** Langue choisie par le destinataire ; nulle : courriel bilingue. */
    public NotificationJpa enLangue(String choisie) {
        this.langue = choisie;
        return this;
    }

    public Suivi suivi() {
        return suivi;
    }

    /** Objet annoncé ; vide pour un avis sans objet suivi. */
    public Optional<ReferenceAvis> reference() {
        return Optional.ofNullable(referenceId).map(objet -> new ReferenceAvis(objet, referenceRang));
    }

    /** Objet annoncé ; nul pour un avis sans objet suivi. */
    public NotificationJpa referencee(ReferenceAvis reference) {
        this.referenceId = reference == null ? null : reference.objet();
        this.referenceRang = reference == null ? null : (short) reference.rang();
        return this;
    }
}
