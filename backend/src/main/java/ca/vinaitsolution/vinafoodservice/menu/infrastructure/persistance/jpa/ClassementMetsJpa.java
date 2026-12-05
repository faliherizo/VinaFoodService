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
import java.util.UUID;

/**
 * Entité JPA de {@code menu.classement_mets} (ADR 0009, 0119) : familles d'aliments d'un mets, écrites par insertion sur la version
 * 0 puis par mise à jour conditionnelle sur la version lue (ADR 0040) ; lue seulement par JPA.
 */
@Entity
@Table(schema = "menu", name = "classement_mets")
@IdClass(ClassementMetsJpa.Cle.class)
public class ClassementMetsJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    @Column(name = "recette_id")
    private UUID recetteId;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(nullable = false)
    private List<UUID> familles;

    @Column(nullable = false)
    private long version;

    @Column(name = "modifie_par", nullable = false)
    private String modifiePar;

    @Column(name = "modifie_le", nullable = false)
    private Instant modifieLe;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID recetteId) implements Serializable {
    }

    protected ClassementMetsJpa() {
    }

    public UUID locataireId() {
        return locataireId;
    }

    public UUID recetteId() {
        return recetteId;
    }

    public List<UUID> familles() {
        return List.copyOf(familles);
    }

    public long version() {
        return version;
    }

    public String modifiePar() {
        return modifiePar;
    }

    public Instant modifieLe() {
        return modifieLe;
    }
}
