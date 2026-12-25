package ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

import java.io.Serializable;
import java.util.UUID;

/**
 * Entité JPA de {@code menu.commentaire_cellule} (ADR 0009 ; VF-90) : commentaire du dernier retour sur un repas d'un jour du cycle.
 * Les commentaires d'un cycle sont remplacés en bloc à chaque enregistrement de son suivi (une nouvelle soumission les efface).
 */
@Entity
@Immutable
@Table(schema = "menu", name = "commentaire_cellule")
@IdClass(CommentaireCelluleJpa.Cle.class)
public class CommentaireCelluleJpa {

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

    @Column(nullable = false)
    private String commentaire;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    /** Repas commenté d'un jour du cycle et son commentaire. */
    public record Cellule(int jour, UUID typeRepasId, String commentaire) {
    }

    protected CommentaireCelluleJpa() {
    }

    public CommentaireCelluleJpa(Cle cle, UUID cycleId, Cellule cellule) {
        this.locataireId = cle.locataireId();
        this.id = cle.id();
        this.cycleId = cycleId;
        this.jour = cellule.jour();
        this.typeRepasId = cellule.typeRepasId();
        this.commentaire = cellule.commentaire();
    }

    public Cellule cellule() {
        return new Cellule(jour, typeRepasId, commentaire);
    }
}
