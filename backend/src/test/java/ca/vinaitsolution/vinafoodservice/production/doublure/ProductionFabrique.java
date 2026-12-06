package ca.vinaitsolution.vinafoodservice.production.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.production.domaine.entite.Perte;
import ca.vinaitsolution.vinafoodservice.production.domaine.entite.Production;
import ca.vinaitsolution.vinafoodservice.production.domaine.entite.Surplus;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.CategoriePerteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.CausePerteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.LieuId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.ObjetPerte;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.PerteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.ProductionId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Quantite;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.QuantitesProduction;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Repas;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Saisie;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SurplusId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Valorisation;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

/** Données de test du module production : fictives, construites par les objets du domaine. */
public final class ProductionFabrique {

    public static final LocalDate JOUR = LocalDate.parse("2026-11-04");
    public static final Instant INSTANT = Instant.parse("2026-11-04T17:30:00Z");
    public static final Acteur CHEF = new Acteur("chef-cuisine");

    private ProductionFabrique() {
    }

    public static Quantite quantite(String valeur) {
        return new Quantite(new BigDecimal(valeur));
    }

    public static Saisie saisie() {
        return new Saisie(CHEF, INSTANT.truncatedTo(ChronoUnit.MICROS));
    }

    public static Repas repas(SiteId site, TypeRepasId type) {
        return new Repas(site, JOUR, type);
    }

    public static SiteId site() {
        return new SiteId(UUID.randomUUID());
    }

    public static TypeRepasId typeRepas() {
        return new TypeRepasId(UUID.randomUUID());
    }

    public static RecetteId recette() {
        return new RecetteId(UUID.randomUUID());
    }

    /** Production d'un mets : planifié, produit (facultatif) et servi (facultatif). */
    public static Production production(LocataireId locataire, Repas repas, RecetteId recette, QuantitesProduction quantites) {
        return new Production(new ProductionId(UUID.randomUUID()), locataire, new Production.Mets(repas, recette, "Poulet à la crème"),
                quantites, Optional.empty(), saisie());
    }

    public static QuantitesProduction quantites(String planifiee, String produite, String servie) {
        return new QuantitesProduction(quantite(planifiee), Optional.ofNullable(produite).map(ProductionFabrique::quantite),
                Optional.ofNullable(servie).map(ProductionFabrique::quantite));
    }

    public static Surplus surplus(LocataireId locataire, Repas repas, Optional<ProductionId> production) {
        return new Surplus(new SurplusId(UUID.randomUUID()), locataire, new Surplus.Mets(repas, recette(), "Poulet à la crème"),
                quantite("12"), new Surplus.Conservation(repas.jour().plusDays(2), new LieuId(UUID.randomUUID()), "Chambre froide"),
                production, saisie());
    }

    /** Perte de portions d'un mets, valorisée à 9,60 $. */
    public static Perte perteMets(LocataireId locataire, SiteId site, String portions) {
        Perte.Constat constat = new Perte.Constat(site, JOUR, Optional.of(typeRepas()),
                ObjetPerte.mets(recette(), "Pouding aux biscuits"), quantite(portions));
        return new Perte(new PerteId(UUID.randomUUID()), locataire, constat, classement(),
                new Perte.Evaluation(Optional.of(new Valorisation(new BigDecimal("9.60"), false)), false), Optional.empty(), saisie());
    }

    /** Perte d'une denrée, dans son unité, sans valeur. */
    public static Perte perteDenree(LocataireId locataire, SiteId site, String quantite) {
        Perte.Constat constat = new Perte.Constat(site, JOUR, Optional.empty(),
                ObjetPerte.denree(UUID.randomUUID(), "Tofu ferme", new UniteId(UUID.randomUUID())), quantite(quantite));
        return new Perte(new PerteId(UUID.randomUUID()), locataire, constat, classement(), new Perte.Evaluation(Optional.empty(), false),
                Optional.empty(), saisie());
    }

    public static Perte.Classement classement() {
        return new Perte.Classement(new CategoriePerteId(UUID.randomUUID()), new CausePerteId(UUID.randomUUID()), Optional.empty(),
                Optional.empty());
    }
}
