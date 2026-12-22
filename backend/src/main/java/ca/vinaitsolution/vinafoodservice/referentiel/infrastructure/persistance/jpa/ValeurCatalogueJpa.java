package ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Entité JPA de {@code referentiel.valeur_catalogue} (ADR 0189) : la clé étrangère composite (tenant, catalogue) interdit de la
 * rattacher au catalogue d'un autre tenant ; modifiée par un {@code update} HQL (présentation, fin d'effet, suspension).
 */
@Entity
@Table(schema = "referentiel", name = "valeur_catalogue")
@IdClass(CatalogueJpa.Cle.class)
public class ValeurCatalogueJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    private UUID id;

    @Column(name = "catalogue_id", nullable = false, updatable = false)
    private UUID catalogueId;

    @Column(nullable = false, updatable = false)
    private String code;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private String libelles;

    @Column(nullable = false)
    private int ordre;

    @Column(name = "effet_du", nullable = false, updatable = false)
    private LocalDate effetDu;

    @Column(name = "effet_au")
    private LocalDate effetAu;

    @Column(name = "est_suspendue", nullable = false)
    private boolean estSuspendue;

    /** Catalogue et code de la valeur. */
    public record Identite(UUID catalogueId, String code) {
    }

    /** Libellés en JSON et ordre d'affichage. */
    public record Presentation(String libelles, int ordre) {
    }

    /** Période d'effet ({@code effetAu} nul : ouverte) et suspension. */
    public record Effet(LocalDate effetDu, LocalDate effetAu, boolean estSuspendue) {
    }

    protected ValeurCatalogueJpa() {
    }

    public ValeurCatalogueJpa(CatalogueJpa.Cle cle, Identite identite, Presentation presentation, Effet effet) {
        this.locataireId = cle.locataireId();
        this.id = cle.id();
        this.catalogueId = identite.catalogueId();
        this.code = identite.code();
        this.libelles = presentation.libelles();
        this.ordre = presentation.ordre();
        this.effetDu = effet.effetDu();
        this.effetAu = effet.effetAu();
        this.estSuspendue = effet.estSuspendue();
    }

    public CatalogueJpa.Cle cle() {
        return new CatalogueJpa.Cle(locataireId, id);
    }

    public Identite identite() {
        return new Identite(catalogueId, code);
    }

    public Presentation presentation() {
        return new Presentation(libelles, ordre);
    }

    public Effet effet() {
        return new Effet(effetDu, effetAu, estSuspendue);
    }
}
