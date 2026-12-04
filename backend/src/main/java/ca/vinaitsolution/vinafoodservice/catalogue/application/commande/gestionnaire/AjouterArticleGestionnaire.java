package ca.vinaitsolution.vinafoodservice.catalogue.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.AjouterArticleCommande;
import ca.vinaitsolution.vinafoodservice.catalogue.application.port.FournisseursCatalogue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.port.ReferencesCatalogue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.ArticleAjouteVue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.FournisseurVue;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.entite.ArticleFournisseur;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.entite.Denree;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.ArticleId;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.CodeProduitFournisseur;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.Conditionnement;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.FacteurConversion;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.FormatArticle;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Optional;
import java.util.UUID;

/**
 * Ajoute l'article d'un fournisseur à une denrée (EF-29), sur la version lue (ADR 0040) : un fournisseur du tenant (organisation
 * partenaire de nature fournisseur), son code produit, le format, une unité de commande en vigueur et le nombre d'unités
 * principales par unité de commande. Un même produit du fournisseur ne désigne qu'une denrée active du tenant.
 */
public class AjouterArticleGestionnaire extends EditionDenreeGestionnaire {

    static final String FOURNISSEUR_INCONNU = "catalogue.article.fournisseur-inconnu";
    static final String UNITE_INCONNUE = "catalogue.article.unite-inconnue";

    private final GenerateurIdentifiant generateur;
    private final FournisseursCatalogue fournisseurs;

    public AjouterArticleGestionnaire(Services services, GenerateurIdentifiant generateur, FournisseursCatalogue fournisseurs) {
        super(services);
        this.generateur = generateur;
        this.fournisseurs = fournisseurs;
    }

    @ModificationConfiguration(domaine = "catalogue.article.ajouter", objet = "denree")
    public ArticleAjouteVue traiter(AjouterArticleCommande commande) {
        Denree courante = charger(commande.locataire(), commande.denree());
        ArticleFournisseur article = article(commande.locataire(), commande.saisie());
        Denree modifiee = courante.ajouterArticle(article, modification(commande.versionLue(), commande.auteur()));
        return new ArticleAjouteVue(article.id().valeur(), enregistrer(modifiee, commande.versionLue()).numero());
    }

    /** Article actif tiré de la saisie ; toutes les erreurs sont rendues ensemble, par champ. */
    private ArticleFournisseur article(LocataireId locataire, AjouterArticleCommande.Saisie saisie) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<UUID> fournisseur = saisie.fournisseurId().filter(id -> estFournisseur(locataire, id));
        if (fournisseur.isEmpty()) {
            erreurs.ajouter("fournisseurId", FOURNISSEUR_INCONNU);
        }
        Optional<CodeProduitFournisseur> code = erreurs.champ(() -> new CodeProduitFournisseur(saisie.codeProduit()));
        Optional<FormatArticle> format = erreurs.champ(() -> new FormatArticle(saisie.format()));
        Optional<UUID> unite = saisie.uniteCommandeId().filter(id -> services().references()
                .enVigueur(locataire, ReferencesCatalogue.Usage.UNITES).contains(id));
        if (unite.isEmpty()) {
            erreurs.ajouter("uniteCommandeId", UNITE_INCONNUE);
        }
        Optional<FacteurConversion> facteur = erreurs.champ(() -> FacteurConversion.dArticle(saisie.facteur()));
        erreurs.verifier();
        return ArticleFournisseur.actif(new ArticleId(generateur.nouveau()), new FournisseurId(fournisseur.get()),
                code.orElseThrow(), new Conditionnement(format.orElseThrow(), new UniteId(unite.get()), facteur.orElseThrow()));
    }

    private boolean estFournisseur(LocataireId locataire, UUID id) {
        return fournisseurs.fournisseurs(locataire).stream().map(FournisseurVue::id).anyMatch(id::equals);
    }
}
