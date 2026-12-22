package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/**
 * Entité JPA de {@code inventaire.prise} (ADR 0009, 0189) : insérée en cours par {@code persist}, terminée par un {@code update} HQL qui
 * ne cite que les colonnes accordées au rôle applicatif ({@code etat}, {@code terminee_le}).
 *
 * <p>Elle n'est pas {@code @Immutable}, puisque la ligne change, mais n'est jamais chargée en session pour être modifiée : la session en
 * réécrirait toutes les colonnes, que le {@code GRANT UPDATE} par colonne refuse (guide 07, « Droits par colonne »). Conversion :
 * {@code InventairePersistanceMappeur}.
 */
@Entity
@Table(schema = "inventaire", name = "prise")
@IdClass(PriseJpa.Cle.class)
public class PriseJpa {

    @Id
    private UUID locataireId;

    @Id
    private UUID id;

    private UUID siteId;

    private UUID periodiciteId;

    private String etat;

    private String commenceePar;

    private Instant commenceeLe;

    private Instant termineeLe;

    /** Clé composée : tenant et identifiant. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    /** Site, périodicité, auteur et instant du commencement. */
    public record Entete(UUID siteId, UUID periodiciteId, String commenceePar, Instant commenceeLe) {
    }

    protected PriseJpa() {
    }

    /** Prise commencée dans l'état donné, sans fin. */
    public PriseJpa(Cle cle, Entete entete, String etat) {
        this.locataireId = cle.locataireId();
        this.id = cle.id();
        this.siteId = entete.siteId();
        this.periodiciteId = entete.periodiciteId();
        this.etat = etat;
        this.commenceePar = entete.commenceePar();
        this.commenceeLe = entete.commenceeLe();
    }
}
