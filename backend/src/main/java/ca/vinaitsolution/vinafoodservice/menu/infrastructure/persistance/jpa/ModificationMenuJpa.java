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
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Entité JPA de {@code menu.modification_menu} (ADR 0009) : historique en ajout seul des remplacements de repas (EF-27). */
@Entity
@Immutable
@Table(schema = "menu", name = "modification_menu")
@IdClass(ModificationMenuJpa.Cle.class)
public class ModificationMenuJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    private UUID id;

    @Column(name = "cycle_id", nullable = false)
    private UUID cycleId;

    @Column(nullable = false)
    private int jour;

    @Column(name = "type_repas_id", nullable = false)
    private UUID typeRepasId;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(nullable = false)
    private List<UUID> avant;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(nullable = false)
    private List<UUID> apres;

    private String motif;

    @Column(nullable = false)
    private String auteur;

    @Column(nullable = false)
    private Instant le;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    /** Choix avant et après, motif, auteur et instant. */
    public record Changement(List<UUID> avant, List<UUID> apres, Optional<String> motif, String auteur, Instant le) {
    }

    protected ModificationMenuJpa() {
    }

    /** Remplacement du repas désigné, sous cet identifiant. */
    public ModificationMenuJpa(UUID id, RepasCycleJpa.Cle repas, Changement changement) {
        this.locataireId = repas.locataireId();
        this.id = id;
        this.cycleId = repas.cycleId();
        this.jour = repas.jour();
        this.typeRepasId = repas.typeRepasId();
        this.avant = List.copyOf(changement.avant());
        this.apres = List.copyOf(changement.apres());
        this.motif = changement.motif().orElse(null);
        this.auteur = changement.auteur();
        this.le = changement.le();
    }

    public int jour() {
        return jour;
    }

    public UUID typeRepasId() {
        return typeRepasId;
    }

    public Changement changement() {
        return new Changement(avant, apres, Optional.ofNullable(motif), auteur, le);
    }
}
