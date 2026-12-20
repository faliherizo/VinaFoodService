package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;
import java.util.Optional;

/**
 * Article qu'une réception attend, figé par la commande envoyée : denrée (nom, unité principale), facteur de l'unité de commande,
 * quantité commandée et prix convenu par unité de commande.
 */
public record ArticleAttendu(DenreeId denree, String nom, UniteId unite, BigDecimal facteur, Commande commande) {

    /** Décimales du coût d'entrée par unité principale (comme le coût unitaire de l'inventaire, ADR 0124). */
    public static final int DECIMALES_COUT = 6;
    private static final int DECIMALES_QUANTITE = 3;

    /** Quantité commandée et prix convenu, par unité de commande. */
    public record Commande(BigDecimal quantite, BigDecimal prix) {

        public Commande {
            Objects.requireNonNull(quantite, "quantite");
            Objects.requireNonNull(prix, "prix");
        }
    }

    public ArticleAttendu {
        Objects.requireNonNull(denree, "denree");
        Objects.requireNonNull(nom, "nom");
        Objects.requireNonNull(unite, "unite");
        Objects.requireNonNull(facteur, "facteur");
        Objects.requireNonNull(commande, "commande");
    }

    /** Article d'une ligne de commande. */
    public static ArticleAttendu de(LigneCommandeFournisseur ligne) {
        LigneCommandeFournisseur.Article article = ligne.article();
        return new ArticleAttendu(article.denree(), article.nom(), article.unite(), article.conditionnement().facteur(),
                new Commande(ligne.commandee().valeur(), ligne.prix()));
    }

    public EcartLivraison ecart(ConstatArticle constat) {
        return EcartLivraison.entre(commande.quantite(), constat.livree().valeur());
    }

    /**
     * Entrée en inventaire de ce qui est gardé (EF-42), en unité principale (3 décimales) au coût du livré par unité principale ; vide
     * si rien n'est gardé.
     */
    public Optional<EntreeRecue> entree(ConstatArticle constat) {
        BigDecimal quantite = constat.acceptee().multiply(facteur).setScale(DECIMALES_QUANTITE, RoundingMode.HALF_UP);
        if (quantite.signum() == 0) {
            return Optional.empty();
        }
        BigDecimal cout = constat.prixEffectif(commande.prix()).divide(facteur, DECIMALES_COUT, RoundingMode.HALF_UP);
        return Optional.of(new EntreeRecue(denree, new EntreeRecue.Quantite(quantite, unite), cout, constat.peremption(),
                constat.lot()));
    }

    /** Retour au fournisseur, valorisé au prix du livré ; vide si l'article est conforme. */
    public Optional<RetourFournisseur> retour(ConstatArticle constat) {
        return constat.retour().map(rendu -> new RetourFournisseur(denree, nom, rendu,
                constat.prixEffectif(commande.prix())));
    }
}
