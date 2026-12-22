package ca.vinaitsolution.vinafoodservice.retention.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/**
 * Entité JPA de {@code archive.document} (MT-08 c, ADR 0031, 0189), en lecture seule : le rôle applicatif n'y a que {@code SELECT},
 * seules les fonctions {@code retention.archiver} et {@code retention.disposer} y écrivent. Le contenu JSON est lu en texte, tel que la
 * base le rend. Conversion : {@code ArchivePersistanceMappeur}.
 */
@Entity
@Immutable
@Table(schema = "archive", name = "document")
@IdClass(ArchiveDocumentJpa.Cle.class)
public class ArchiveDocumentJpa {

    @Id
    private UUID locataireId;

    @Id
    private UUID id;

    private String famille;

    private String categorie;

    private UUID sourceId;

    private Instant referenceLe;

    private Instant archiveLe;

    @JdbcTypeCode(SqlTypes.JSON)
    private String contenu;

    /** Clé composée : tenant et identifiant. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    protected ArchiveDocumentJpa() {
    }

    public UUID id() {
        return id;
    }

    public String famille() {
        return famille;
    }

    public String categorie() {
        return categorie;
    }

    public UUID sourceId() {
        return sourceId;
    }

    public Instant referenceLe() {
        return referenceLe;
    }

    public Instant archiveLe() {
        return archiveLe;
    }

    public String contenu() {
        return contenu;
    }
}
