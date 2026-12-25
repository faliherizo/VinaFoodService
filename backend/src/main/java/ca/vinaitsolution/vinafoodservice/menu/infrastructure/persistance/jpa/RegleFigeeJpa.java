package ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.io.Serializable;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Entité JPA de {@code menu.regle_figee} (ADR 0009 ; VF-90, ADR 0205) : une règle telle qu'elle a validé un cycle à son approbation
 * (contenu et version de la règle), en ajout seul. Chaque paramètre est une colonne typée, comme dans {@code menu.regle_composition}.
 */
@Entity
@Immutable
@Table(schema = "menu", name = "regle_figee")
@IdClass(RegleFigeeJpa.Cle.class)
public class RegleFigeeJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    private UUID id;

    @Column(name = "cycle_id", nullable = false)
    private UUID cycleId;

    @Column(name = "regle_id", nullable = false)
    private UUID regleId;

    @Column(name = "regle_version", nullable = false)
    private long regleVersion;

    @Column(nullable = false)
    private String strategie;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(nullable = false)
    private List<UUID> familles;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "accords_premiere", nullable = false)
    private List<UUID> accordsPremiere;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "accords_seconde", nullable = false)
    private List<UUID> accordsSeconde;

    private Integer seuil;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "types_repas", nullable = false)
    private List<UUID> typesRepas;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "types_plat", nullable = false)
    private List<UUID> typesPlat;

    @Column(nullable = false)
    private String severite;

    @Column(name = "type_site_id")
    private UUID typeSiteId;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    /** Cycle approuvé qui a figé la règle. */
    public record Cycle(UUID locataireId, UUID cycleId) {
    }

    /** Règle d'origine, sa version, stratégie, sévérité et portée. */
    public record Definition(UUID regleId, long version, String strategie, String severite, Optional<UUID> typeSiteId) {
    }

    protected RegleFigeeJpa() {
    }

    public RegleFigeeJpa(Cle cle, Cycle cycle, Definition definition, RegleCompositionJpa.Parametres parametres) {
        this.locataireId = cle.locataireId();
        this.id = cle.id();
        this.cycleId = cycle.cycleId();
        this.regleId = definition.regleId();
        this.regleVersion = definition.version();
        this.strategie = definition.strategie();
        this.severite = definition.severite();
        this.typeSiteId = definition.typeSiteId().orElse(null);
        this.familles = List.copyOf(parametres.familles());
        this.accordsPremiere = List.copyOf(parametres.accordsPremiere());
        this.accordsSeconde = List.copyOf(parametres.accordsSeconde());
        this.seuil = parametres.seuil().orElse(null);
        this.typesRepas = List.copyOf(parametres.typesRepas());
        this.typesPlat = List.copyOf(parametres.typesPlat());
    }

    public Definition definition() {
        return new Definition(regleId, regleVersion, strategie, severite, Optional.ofNullable(typeSiteId));
    }

    public RegleCompositionJpa.Parametres parametres() {
        return new RegleCompositionJpa.Parametres(familles, accordsPremiere, accordsSeconde, Optional.ofNullable(seuil), typesRepas,
                typesPlat);
    }
}
