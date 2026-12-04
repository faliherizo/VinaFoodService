package ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.catalogue.domaine.entite.ArticleFournisseur;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.entite.Denree;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.AllergeneId;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.ArticleId;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.BaseNutritive;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.CategorieId;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.CodeDenree;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.CodeProduitFournisseur;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.Conditionnement;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.FacteurConversion;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.FormatArticle;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.NomDenree;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.Nutriment;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.PresenceAllergene;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.Quantite;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.SourceValeurs;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.ValeursNutritives;
import ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.persistance.jpa.AllergeneDenreeJpa;
import ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.persistance.jpa.ArticleFournisseurJpa;
import ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.persistance.jpa.ConversionUniteJpa;
import ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.persistance.jpa.DenreeJpa;
import ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.persistance.jpa.NutrimentDenreeJpa;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/** Entités JPA ⇄ agrégat {@link Denree} (les vues sont produites par {@link CatalogueVueMappeur}). */
public final class CataloguePersistanceMappeur {

    private CataloguePersistanceMappeur() {
    }

    public static DenreeJpa enregistrement(Denree denree) {
        Denree.Identite identite = denree.identite();
        Denree.Contenu contenu = denree.contenu();
        UUID locataire = identite.locataire().valeur();
        Revision revision = denree.revision();
        return new DenreeJpa(new DenreeJpa.Identite(identite.id().valeur(), locataire, identite.unitePrincipale().valeur()),
                new DenreeJpa.Description(new DenreeJpa.Fiche(contenu.fiche().code().valeur(), contenu.fiche().nom().valeur(),
                        contenu.fiche().categorie().valeur(), contenu.estActive()), nutrition(contenu.valeursNutritives())),
                new DenreeJpa.Suivi(revision.version().numero(), revision.auteur().map(Acteur::sujet).orElse(null), revision.le()),
                lignes(locataire, contenu));
    }

    private static DenreeJpa.Nutrition nutrition(Optional<ValeursNutritives> valeurs) {
        return valeurs.map(declarees -> new DenreeJpa.Nutrition(declarees.base().name(),
                        declarees.portion().map(Quantite::valeur).orElse(null),
                        declarees.portion().map(portion -> portion.unite().valeur()).orElse(null),
                        declarees.source().map(SourceValeurs::valeur).orElse(null)))
                .orElse(new DenreeJpa.Nutrition(null, null, null, null));
    }

    private static DenreeJpa.Lignes lignes(UUID locataire, Denree.Contenu contenu) {
        return new DenreeJpa.Lignes(
                contenu.fiche().allergenes().entrySet().stream().map(allergene -> new AllergeneDenreeJpa(locataire,
                        allergene.getKey().valeur(), allergene.getValue().name())).collect(Collectors.toSet()),
                contenu.valeursNutritives().map(ValeursNutritives::quantites).orElse(Map.of()).entrySet().stream()
                        .map(quantite -> new NutrimentDenreeJpa(locataire, quantite.getKey().name(), quantite.getValue()))
                        .collect(Collectors.toSet()),
                contenu.conversions().entrySet().stream().map(conversion -> new ConversionUniteJpa(locataire,
                        conversion.getKey().valeur(), conversion.getValue().valeur())).collect(Collectors.toSet()),
                contenu.articles().stream().map(article -> article(locataire, article)).collect(Collectors.toSet()));
    }

    private static ArticleFournisseurJpa article(UUID locataire, ArticleFournisseur article) {
        Conditionnement conditionnement = article.conditionnement();
        return new ArticleFournisseurJpa(locataire, article.id().valeur(),
                new ArticleFournisseurJpa.Produit(article.fournisseur().valeur(), article.code().valeur()),
                new ArticleFournisseurJpa.Conditionnement(conditionnement.format().valeur(), conditionnement.uniteCommande().valeur(),
                        conditionnement.facteur().valeur(), article.estActif()));
    }

    public static Denree denree(DenreeJpa ligne) {
        DenreeJpa.Fiche fiche = ligne.fiche();
        Map<AllergeneId, PresenceAllergene> allergenes = ligne.allergenes().stream().collect(Collectors.toMap(
                allergene -> new AllergeneId(allergene.allergeneId()), allergene -> PresenceAllergene.valueOf(allergene.presence())));
        Map<UniteId, FacteurConversion> conversions = ligne.conversions().stream().collect(Collectors.toMap(
                conversion -> new UniteId(conversion.uniteId()), conversion -> new FacteurConversion(conversion.facteur())));
        Denree.Contenu contenu = new Denree.Contenu(new Denree.Fiche(new CodeDenree(fiche.code()), new NomDenree(fiche.nom()),
                new CategorieId(fiche.categorieId()), allergenes), fiche.estActive(), valeurs(ligne), conversions,
                ligne.articles().stream().sorted(Comparator.comparing(ArticleFournisseurJpa::codeProduit)
                        .thenComparing(ArticleFournisseurJpa::id)).map(CataloguePersistanceMappeur::article).toList());
        return new Denree(new Denree.Identite(new DenreeId(ligne.id()), new LocataireId(ligne.locataireId()),
                new UniteId(ligne.unitePrincipaleId())), contenu, revision(ligne.suivi()));
    }

    public static Revision revision(DenreeJpa.Suivi suivi) {
        return new Revision(new VersionAgregat(suivi.version()), Optional.ofNullable(suivi.modifiePar()).map(Acteur::new),
                suivi.modifieLe());
    }

    private static Optional<ValeursNutritives> valeurs(DenreeJpa ligne) {
        DenreeJpa.Nutrition nutrition = ligne.nutrition();
        if (nutrition.base() == null) {
            return Optional.empty();
        }
        Map<Nutriment, BigDecimal> quantites = new EnumMap<>(Nutriment.class);
        ligne.nutriments().forEach(nutriment -> quantites.put(Nutriment.valueOf(nutriment.nutriment()), nutriment.quantite()));
        Optional<Quantite> portion = Optional.ofNullable(nutrition.portionValeur())
                .map(valeur -> new Quantite(valeur, new UniteId(nutrition.portionUniteId())));
        return Optional.of(new ValeursNutritives(BaseNutritive.valueOf(nutrition.base()), portion, quantites,
                Optional.ofNullable(nutrition.source()).map(SourceValeurs::new)));
    }

    private static ArticleFournisseur article(ArticleFournisseurJpa ligne) {
        return new ArticleFournisseur(new ArticleId(ligne.id()), new FournisseurId(ligne.fournisseurId()),
                new CodeProduitFournisseur(ligne.codeProduit()), new Conditionnement(new FormatArticle(ligne.format()),
                new UniteId(ligne.uniteCommandeId()), new FacteurConversion(ligne.facteur())), ligne.estActif());
    }
}
