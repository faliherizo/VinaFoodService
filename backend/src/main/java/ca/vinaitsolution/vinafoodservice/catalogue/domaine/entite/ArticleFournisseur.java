package ca.vinaitsolution.vinafoodservice.catalogue.domaine.entite;

import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.ArticleId;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.CodeProduitFournisseur;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.Conditionnement;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.FournisseurId;

import java.util.Objects;

/**
 * Article d'un fournisseur (EF-29) : la denrée telle qu'un fournisseur la vend, sous son code produit et dans son conditionnement.
 * Son identifiant ne change jamais : les prix (VF-03) s'y rattacheront. Un article n'est jamais supprimé, seulement retiré.
 */
public record ArticleFournisseur(ArticleId id, FournisseurId fournisseur, CodeProduitFournisseur code, Conditionnement conditionnement,
                                 boolean estActif) {

    public ArticleFournisseur {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(fournisseur, "fournisseur");
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(conditionnement, "conditionnement");
    }

    /** Nouvel article, actif. */
    public static ArticleFournisseur actif(ArticleId id, FournisseurId fournisseur, CodeProduitFournisseur code,
                                           Conditionnement conditionnement) {
        return new ArticleFournisseur(id, fournisseur, code, conditionnement, true);
    }

    public ArticleFournisseur retire() {
        return new ArticleFournisseur(id, fournisseur, code, conditionnement, false);
    }

    /** Vrai si les deux articles sont actifs et désignent le même produit du même fournisseur. */
    public boolean designeLeMemeProduitQue(ArticleFournisseur autre) {
        return estActif && autre.estActif && fournisseur.equals(autre.fournisseur) && code.equals(autre.code);
    }
}
