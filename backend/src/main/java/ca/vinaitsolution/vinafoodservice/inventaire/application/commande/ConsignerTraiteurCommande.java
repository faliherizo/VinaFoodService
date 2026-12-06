package ca.vinaitsolution.vinafoodservice.inventaire.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Demande de traiteur servie à un site (VF-30, ADR 0145) : chaque article de la proposition sort de l'inventaire — un mets par les
 * ingrédients de sa composition prévue, une denrée directement dans son unité.
 */
public record ConsignerTraiteurCommande(LocataireId locataire, SiteId site, UUID demande, Servis servis) {

    /** Article servi : rang dans la proposition, mets ou denrée, quantité (portions ou unité de la denrée). */
    public record Article(int rang, boolean estUnMets, UUID objet, BigDecimal quantite, Optional<UUID> unite) {

        public Article {
            Objects.requireNonNull(objet, "objet");
            Objects.requireNonNull(quantite, "quantite");
            Objects.requireNonNull(unite, "unite");
        }
    }

    /** Articles servis, personne qui les a servis et instant du service. */
    public record Servis(List<Article> articles, Acteur par, Instant le) {

        public Servis {
            articles = List.copyOf(articles);
            Objects.requireNonNull(par, "par");
            Objects.requireNonNull(le, "le");
        }
    }

    public ConsignerTraiteurCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(site, "site");
        Objects.requireNonNull(demande, "demande");
        Objects.requireNonNull(servis, "servis");
    }
}
