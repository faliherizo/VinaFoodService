package ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.io.Serializable;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Entité JPA de {@code menu.regle_composition} (ADR 0009, 0119) : insérée à la création, puis écrite par la seule mise à jour
 * conditionnelle sur la version lue (ADR 0040) ; les colonnes ne sont donc pas modifiables par la session. Chaque paramètre est une
 * colonne typée.
 */
@Entity
@Table(schema = "menu", name = "regle_composition")
@IdClass(RegleCompositionJpa.Cle.class)
public class RegleCompositionJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    private UUID id;

    @Column(nullable = false, updatable = false)
    private String strategie;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(nullable = false, updatable = false)
    private List<UUID> familles;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "accords_premiere", nullable = false, updatable = false)
    private List<UUID> accordsPremiere;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "accords_seconde", nullable = false, updatable = false)
    private List<UUID> accordsSeconde;

    @Column(updatable = false)
    private Integer seuil;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "types_repas", nullable = false, updatable = false)
    private List<UUID> typesRepas;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "types_plat", nullable = false, updatable = false)
    private List<UUID> typesPlat;

    @Column(nullable = false, updatable = false)
    private String severite;

    @Column(name = "est_active", nullable = false, updatable = false)
    private boolean estActive;

    @Column(name = "type_site_id", updatable = false)
    private UUID typeSiteId;

    @Column(nullable = false, updatable = false)
    private long version;

    @Column(name = "modifie_par", nullable = false, updatable = false)
    private String modifiePar;

    @Column(name = "modifie_le", nullable = false, updatable = false)
    private Instant modifieLe;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    /** Paramètres de la règle ; les accords sont deux listes alignées. */
    public record Parametres(List<UUID> familles, List<UUID> accordsPremiere, List<UUID> accordsSeconde, Optional<Integer> seuil,
                             List<UUID> typesRepas, List<UUID> typesPlat) {
    }

    /** Stratégie, sévérité, activité, portée (type de site, VF-90 ; absente : tous les sites) et révision. */
    public record Definition(String strategie, String severite, boolean estActive, Optional<UUID> typeSiteId, Revision revision) {
    }

    /** Version, auteur et instant de la dernière écriture. */
    public record Revision(long version, String modifiePar, Instant modifieLe) {
    }

    protected RegleCompositionJpa() {
    }

    public RegleCompositionJpa(Cle cle, Definition definition, Parametres parametres) {
        this.locataireId = cle.locataireId();
        this.id = cle.id();
        this.strategie = definition.strategie();
        this.severite = definition.severite();
        this.estActive = definition.estActive();
        this.typeSiteId = definition.typeSiteId().orElse(null);
        this.version = definition.revision().version();
        this.modifiePar = definition.revision().modifiePar();
        this.modifieLe = definition.revision().modifieLe();
        this.familles = parametres.familles();
        this.accordsPremiere = parametres.accordsPremiere();
        this.accordsSeconde = parametres.accordsSeconde();
        this.seuil = parametres.seuil().orElse(null);
        this.typesRepas = parametres.typesRepas();
        this.typesPlat = parametres.typesPlat();
    }

    public UUID locataireId() {
        return locataireId;
    }

    public UUID id() {
        return id;
    }

    public Definition definition() {
        return new Definition(strategie, severite, estActive, Optional.ofNullable(typeSiteId), new Revision(version, modifiePar, modifieLe));
    }

    public Parametres parametres() {
        return new Parametres(familles, accordsPremiere, accordsSeconde, Optional.ofNullable(seuil), typesRepas, typesPlat);
    }
}
