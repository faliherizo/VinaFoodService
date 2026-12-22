package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/**
 * Entité JPA de {@code finance.piece_jointe_demande} (ADR 0189) : métadonnées d'une pièce jointe d'une demande (VF-41), en ajout
 * seul. Jamais chargée ni modifiée en session : écrite par des instructions HQL, lue par projection.
 */
@Entity
@Immutable
@Table(schema = "finance", name = "piece_jointe_demande")
@IdClass(PieceJointeDemandeJpa.Cle.class)
public class PieceJointeDemandeJpa {

    @Id
    private UUID locataireId;

    @Id
    private UUID id;

    private UUID demandeId;

    private String nom;

    private String typeMedia;

    private int taille;

    private String empreinte;

    private String deposeePar;

    private Instant deposeeLe;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    protected PieceJointeDemandeJpa() {
    }
}
