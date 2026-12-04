package ca.vinaitsolution.vinafoodservice.catalogue.doublure;

import ca.vinaitsolution.vinafoodservice.catalogue.domaine.entite.ArticleFournisseur;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.entite.Denree;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.AllergeneId;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.ArticleId;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.CategorieId;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.CodeDenree;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.CodeProduitFournisseur;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.Conditionnement;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.FacteurConversion;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.FormatArticle;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.NomDenree;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.PresenceAllergene;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/** Denrées d'essai (valeurs fictives). */
public final class CatalogueFabrique {

    public static final Acteur AUTEUR = new Acteur("auteur-essai");
    public static final Instant INSTANT = Instant.parse("2026-12-01T14:00:00Z");

    private CatalogueFabrique() {
    }

    /** Nouvelle denrée active du tenant, à la version initiale, avec ce code et cette unité principale. */
    public static Denree denree(LocataireId locataire, String code, UniteId unitePrincipale) {
        return Denree.nouvelle(new Denree.Identite(new DenreeId(UUID.randomUUID()), locataire, unitePrincipale),
                fiche(code, "Poitrine de poulet", new CategorieId(UUID.randomUUID()), Map.of()), Revision.initiale(AUTEUR, INSTANT));
    }

    public static Denree denree(LocataireId locataire, String code) {
        return denree(locataire, code, unite());
    }

    public static Denree.Fiche fiche(String code, String nom, CategorieId categorie, Map<AllergeneId, PresenceAllergene> allergenes) {
        return new Denree.Fiche(new CodeDenree(code), new NomDenree(nom), categorie, allergenes);
    }

    /** Modification préparée sur la version courante de la denrée. */
    public static Modification surVersion(Denree denree) {
        return new Modification(denree.revision().version(), AUTEUR, INSTANT.plusSeconds(60));
    }

    public static Modification surVersion(long version) {
        return new Modification(new VersionAgregat(version), AUTEUR, INSTANT.plusSeconds(60));
    }

    public static ArticleFournisseur article(FournisseurId fournisseur, String code, String facteur) {
        return ArticleFournisseur.actif(new ArticleId(UUID.randomUUID()), fournisseur, new CodeProduitFournisseur(code),
                new Conditionnement(new FormatArticle("Caisse de 4 × 4,5 kg"), unite(), new FacteurConversion(new BigDecimal(facteur))));
    }

    /** Autant de conversions d'unités distinctes, de facteur 1. */
    public static Map<UniteId, FacteurConversion> conversions(int nombre) {
        return IntStream.range(0, nombre).boxed()
                .collect(Collectors.toMap(i -> unite(), i -> new FacteurConversion(BigDecimal.ONE)));
    }

    /** La denrée, à laquelle on a ajouté autant d'articles de fournisseurs distincts, un par version. */
    public static Denree avecArticles(Denree denree, int nombre) {
        return IntStream.range(0, nombre).boxed().reduce(denree,
                (courante, i) -> courante.ajouterArticle(article(fournisseur(), "DN-" + i, "1"), surVersion(courante)), (a, b) -> b);
    }

    public static FournisseurId fournisseur() {
        return new FournisseurId(UUID.randomUUID());
    }

    public static UniteId unite() {
        return new UniteId(UUID.randomUUID());
    }

    public static AllergeneId allergene() {
        return new AllergeneId(UUID.randomUUID());
    }
}
