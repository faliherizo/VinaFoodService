package ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.UUID;

/** Entité JPA de {@code traiteur.article_propose} (ADR 0009) : proposition écrite une fois, à l'acceptation. */
@Entity
@Table(schema = "traiteur", name = "article_propose")
public class ArticleProposeJpa {

    @Id
    private UUID id;

    private UUID locataireId;

    private UUID demandeId;

    private int rang;

    private String nature;

    private UUID objetId;

    private String nom;

    private BigDecimal quantite;

    private UUID uniteId;

    protected ArticleProposeJpa() {
    }

    /** Rang, nature, objet, nom retenu, quantité et unité (nulle pour un mets). */
    public record Contenu(int rang, String nature, UUID objetId, String nom, BigDecimal quantite, UUID uniteId) {
    }

    public Contenu contenu() {
        return new Contenu(rang, nature, objetId, nom, quantite, uniteId);
    }
}
