package ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.UUID;

/** Entité JPA de {@code traiteur.article_propose} (ADR 0009) : proposition écrite une fois, à l'acceptation. */
@Entity
@Table(schema = "traiteur", name = "article_propose")
@IdClass(ArticleProposeJpa.Cle.class)
public class ArticleProposeJpa {

    @Id
    private UUID locataireId;

    @Id
    private UUID id;

    private UUID demandeId;

    private int rang;

    private String nature;

    private UUID objetId;

    private String nom;

    private BigDecimal quantite;

    private UUID uniteId;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    protected ArticleProposeJpa() {
    }

    /** Rang, nature, objet, nom retenu, quantité et unité (nulle pour un mets). */
    public record Contenu(int rang, String nature, UUID objetId, String nom, BigDecimal quantite, UUID uniteId) {
    }

    public ArticleProposeJpa(Cle cle, UUID demandeId, Contenu contenu) {
        this.locataireId = cle.locataireId();
        this.id = cle.id();
        this.demandeId = demandeId;
        this.rang = contenu.rang();
        this.nature = contenu.nature();
        this.objetId = contenu.objetId();
        this.nom = contenu.nom();
        this.quantite = contenu.quantite();
        this.uniteId = contenu.uniteId();
    }

    public Contenu contenu() {
        return new Contenu(rang, nature, objetId, nom, quantite, uniteId);
    }
}
