package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Entité JPA de {@code prevision.presence_reelle} (ADR 0009), en lecture : l'écriture passe par
 * {@code PresenceReelleDepot.enregistrer}, seule à corriger une saisie sans course entre deux premières saisies.
 */
@Entity
@Table(schema = "prevision", name = "presence_reelle")
public class PresenceReelleJpa {

    @Id
    private UUID id;

    @Column(name = "locataire_id", nullable = false, updatable = false)
    private UUID locataireId;

    @Column(name = "site_id", nullable = false, updatable = false)
    private UUID siteId;

    @Column(name = "jour", nullable = false, updatable = false)
    private LocalDate jour;

    @Column(name = "type_repas_id", nullable = false, updatable = false)
    private UUID typeRepasId;

    @Column(name = "nombre", nullable = false)
    private int nombre;

    @Column(name = "saisie_par", nullable = false)
    private String saisiePar;

    @Column(name = "saisie_le", nullable = false)
    private Instant saisieLe;

    protected PresenceReelleJpa() {
    }

    public PresenceReelleJpa(Cle cle, Saisie saisie) {
        this.id = cle.id();
        this.locataireId = cle.locataireId();
        this.siteId = cle.siteId();
        this.jour = cle.jour();
        this.typeRepasId = cle.typeRepasId();
        this.nombre = saisie.nombre();
        this.saisiePar = saisie.par();
        this.saisieLe = saisie.le();
    }

    /** Identifiants et repas : ce qui ne change jamais. */
    public record Cle(UUID id, UUID locataireId, UUID siteId, LocalDate jour, UUID typeRepasId) {
    }

    /** Ce que change chaque correction. */
    public record Saisie(int nombre, String par, Instant le) {
    }

    public Cle cle() {
        return new Cle(id, locataireId, siteId, jour, typeRepasId);
    }

    public Saisie saisie() {
        return new Saisie(nombre, saisiePar, saisieLe);
    }
}
