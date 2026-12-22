package ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/**
 * Entité JPA de {@code referentiel.catalogue} (ADR 0189) : le code n'est jamais réécrit, le rôle applicatif ne peut modifier que les
 * libellés et la révision (droits par colonne) ; la modification passe donc par un {@code update} HQL qui ne cite que ces colonnes.
 */
@Entity
@Table(schema = "referentiel", name = "catalogue")
@IdClass(CatalogueJpa.Cle.class)
public class CatalogueJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    private UUID id;

    @Column(nullable = false, updatable = false)
    private String code;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private String libelles;

    @Column(nullable = false)
    private long version;

    @Column(name = "modifie_par")
    private String modifiePar;

    @Column(name = "modifie_le")
    private Instant modifieLe;

    /** Valeur par défaut de la base ; instant de la version d'un catalogue antérieur au suivi des versions (VM-03). */
    @Column(name = "cree_le", insertable = false, updatable = false)
    private Instant creeLe;

    /** Clé composée : tenant et identifiant. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    /** Version, auteur (absent avant le suivi des versions) et instant de la version courante. */
    public record Revision(long version, String par, Instant le) {
    }

    protected CatalogueJpa() {
    }

    public CatalogueJpa(Cle cle, String code, String libelles, Revision revision) {
        this.locataireId = cle.locataireId();
        this.id = cle.id();
        this.code = code;
        this.libelles = libelles;
        this.version = revision.version();
        this.modifiePar = revision.par();
        this.modifieLe = revision.le();
    }

    public Cle cle() {
        return new Cle(locataireId, id);
    }

    public String code() {
        return code;
    }

    public String libelles() {
        return libelles;
    }

    /** Révision courante ; un catalogue jamais modifié depuis le suivi des versions date de sa création. */
    public Revision revision() {
        return new Revision(version, modifiePar, modifieLe == null ? creeLe : modifieLe);
    }
}
