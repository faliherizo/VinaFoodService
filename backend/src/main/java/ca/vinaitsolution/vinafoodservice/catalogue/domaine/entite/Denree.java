package ca.vinaitsolution.vinafoodservice.catalogue.domaine.entite;

import ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception.ArticleDejaReference;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception.ArticleIntrouvable;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception.DenreeRetiree;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception.PlafondArticlesAtteint;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.AllergeneId;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.ArticleId;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.CategorieId;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.CodeDenree;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.FacteurConversion;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.NomDenree;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.PresenceAllergene;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.ValeursNutritives;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Denrée du catalogue centralisé du tenant (EF-29) : code produit, nom, catégorie, unité principale, allergènes, valeurs nutritives
 * (EF-30), conversions vers l'unité principale (ADR 0103) et articles des fournisseurs. Immuable : chaque modification, préparée
 * sur la version lue (ADR 0040), rend la denrée suivante. Une denrée retirée reste lisible mais ne se modifie plus.
 */
public final class Denree {

    public static final int CONVERSIONS_MAX = 20;
    public static final int ARTICLES_MAX = 50;
    public static final String CONVERSION_UNITE_PRINCIPALE = "catalogue.conversion.unite-principale";
    public static final String CONVERSIONS_TROP_NOMBREUSES = "catalogue.conversion.trop-nombreuses";

    private final Identite identite;
    private final Contenu contenu;
    private final Revision revision;

    /** Identifiant, tenant et unité principale : fixés à la création, puisque les conversions et les articles s'y rapportent. */
    public record Identite(DenreeId id, LocataireId locataire, UniteId unitePrincipale) {

        public Identite {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(locataire, "locataire");
            Objects.requireNonNull(unitePrincipale, "unitePrincipale");
        }
    }

    /** Ce que la commande « Modifier » change : code, nom, catégorie et allergènes déclarés. */
    public record Fiche(CodeDenree code, NomDenree nom, CategorieId categorie, Map<AllergeneId, PresenceAllergene> allergenes) {

        public Fiche {
            Objects.requireNonNull(code, "code");
            Objects.requireNonNull(nom, "nom");
            Objects.requireNonNull(categorie, "categorie");
            allergenes = Map.copyOf(allergenes);
        }
    }

    /** État courant de la denrée ; un article ajouté se place après les autres. */
    public record Contenu(Fiche fiche, boolean estActive, Optional<ValeursNutritives> valeursNutritives,
                          Map<UniteId, FacteurConversion> conversions, List<ArticleFournisseur> articles) {

        public Contenu {
            Objects.requireNonNull(fiche, "fiche");
            Objects.requireNonNull(valeursNutritives, "valeursNutritives");
            conversions = Map.copyOf(conversions);
            articles = List.copyOf(articles);
        }

        static Contenu initial(Fiche fiche) {
            return new Contenu(fiche, true, Optional.empty(), Map.of(), List.of());
        }

        Contenu avecFiche(Fiche nouvelle) {
            return new Contenu(nouvelle, estActive, valeursNutritives, conversions, articles);
        }

        Contenu avecValeurs(ValeursNutritives valeurs) {
            return new Contenu(fiche, estActive, Optional.of(valeurs), conversions, articles);
        }

        Contenu avecConversions(Map<UniteId, FacteurConversion> nouvelles) {
            return new Contenu(fiche, estActive, valeursNutritives, nouvelles, articles);
        }

        Contenu avecArticles(List<ArticleFournisseur> nouveaux) {
            return new Contenu(fiche, estActive, valeursNutritives, conversions, nouveaux);
        }

        Contenu retire() {
            return new Contenu(fiche, false, valeursNutritives, conversions, articles);
        }
    }

    public Denree(Identite identite, Contenu contenu, Revision revision) {
        this.identite = Objects.requireNonNull(identite, "identite");
        this.contenu = Objects.requireNonNull(contenu, "contenu");
        this.revision = Objects.requireNonNull(revision, "revision");
    }

    /** Nouvelle denrée, active, sans valeurs nutritives, conversion ni article (EF-29). */
    public static Denree nouvelle(Identite identite, Fiche fiche, Revision initiale) {
        return new Denree(identite, Contenu.initial(fiche), initiale);
    }

    public Denree modifier(Fiche fiche, Modification modification) {
        return evoluer(modification, () -> contenu.avecFiche(fiche));
    }

    /** Remplace les valeurs nutritives (EF-30). */
    public Denree definirValeursNutritives(ValeursNutritives valeurs, Modification modification) {
        return evoluer(modification, () -> contenu.avecValeurs(Objects.requireNonNull(valeurs, "valeurs")));
    }

    /**
     * Remplace les conversions vers l'unité principale (ADR 0103) ; l'unité principale ne se convertit pas vers elle-même.
     *
     * @throws ValidationEchouee sur le champ {@code conversions} : unité principale citée, ou plus de {@value #CONVERSIONS_MAX}
     */
    public Denree definirConversions(Map<UniteId, FacteurConversion> conversions, Modification modification) {
        return evoluer(modification, () -> {
            if (conversions.containsKey(identite.unitePrincipale())) {
                throw ValidationEchouee.surLeChamp("conversions", CONVERSION_UNITE_PRINCIPALE);
            }
            if (conversions.size() > CONVERSIONS_MAX) {
                throw ValidationEchouee.surLeChamp("conversions", CONVERSIONS_TROP_NOMBREUSES);
            }
            return contenu.avecConversions(conversions);
        });
    }

    /**
     * @throws PlafondArticlesAtteint si la denrée a déjà {@value #ARTICLES_MAX} articles, retirés compris
     * @throws ArticleDejaReference   si un article actif de la denrée désigne déjà ce produit du fournisseur
     */
    public Denree ajouterArticle(ArticleFournisseur article, Modification modification) {
        return evoluer(modification, () -> {
            if (contenu.articles().size() >= ARTICLES_MAX) {
                throw new PlafondArticlesAtteint();
            }
            if (contenu.articles().stream().anyMatch(article::designeLeMemeProduitQue)) {
                throw new ArticleDejaReference();
            }
            List<ArticleFournisseur> articles = new ArrayList<>(contenu.articles());
            articles.add(article);
            return contenu.avecArticles(articles);
        });
    }

    /** Retire un article ; sans autre effet s'il l'était déjà. @throws ArticleIntrouvable si la denrée n'a pas cet article */
    public Denree retirerArticle(ArticleId article, Modification modification) {
        return evoluer(modification, () -> {
            if (contenu.articles().stream().noneMatch(existant -> existant.id().equals(article))) {
                throw new ArticleIntrouvable();
            }
            return contenu.avecArticles(contenu.articles().stream()
                    .map(existant -> existant.id().equals(article) ? existant.retire() : existant).toList());
        });
    }

    /** Retire la denrée du catalogue ; elle reste lisible, puisque les données passées la citent. */
    public Denree retirer(Modification modification) {
        return evoluer(modification, contenu::retire);
    }

    /**
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente si la version lue est dépassée
     * @throws DenreeRetiree si la denrée est retirée
     */
    private Denree evoluer(Modification modification, Supplier<Contenu> changement) {
        Revision suivante = revision.succeder(modification);
        if (!contenu.estActive()) {
            throw new DenreeRetiree();
        }
        return new Denree(identite, changement.get(), suivante);
    }

    public Identite identite() {
        return identite;
    }

    public DenreeId id() {
        return identite.id();
    }

    public LocataireId locataire() {
        return identite.locataire();
    }

    public Contenu contenu() {
        return contenu;
    }

    public Revision revision() {
        return revision;
    }
}
