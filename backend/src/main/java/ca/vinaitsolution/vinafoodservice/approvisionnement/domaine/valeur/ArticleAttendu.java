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

    /** Le même article attendu pour une autre quantité (le reliquat d'une réception suivante, VF-91), au même prix convenu. */
    public ArticleAttendu attendant(BigDecimal quantite) {
        return new ArticleAttendu(denree, nom, unite, facteur, new Commande(quantite, commande.prix()));
    }

    /** Quantité restant à livrer après ce constat (attendue − livrée), au moins zéro (VF-91). */
    public BigDecimal restante(ConstatArticle constat) {
        return commande.quantite().subtract(constat.livree().valeur()).max(BigDecimal.ZERO);
    }

    /** Écart de prix et facteurs d'une substitution par une autre denrée (VF-91) ; vide sans produit substitué. */
    public Optional<EcartSubstitution> ecartSubstitution(ConstatArticle constat) {
        return constat.substitution().flatMap(substitution -> substitution.produit().map(produit -> EcartSubstitution.entre(
                commande.prix(), facteur, substitution.prixEffectif(commande.prix()), produit.facteur())));
    }

    public EcartLivraison ecart(ConstatArticle constat) {
        return EcartLivraison.entre(commande.quantite(), constat.livree().valeur());
    }

    /**
     * Entrée en inventaire de ce qui est gardé (EF-42), en unité principale (3 décimales) au coût du livré par unité principale ; vide
     * si rien n'est gardé. Un produit d'une autre denrée accepté à la place entre sous sa denrée, son unité principale et son facteur
     * (VF-91).
     */
    public Optional<EntreeRecue> entree(ConstatArticle constat) {
        Optional<ProduitSubstitue> substitut = constat.substitutGarde();
        DenreeId entrante = substitut.map(ProduitSubstitue::denree).orElse(denree);
        UniteId uniteEntrante = substitut.map(ProduitSubstitue::unite).orElse(unite);
        BigDecimal facteurEntrant = substitut.map(ProduitSubstitue::facteur).orElse(facteur);
        BigDecimal quantite = constat.acceptee().multiply(facteurEntrant).setScale(DECIMALES_QUANTITE, RoundingMode.HALF_UP);
        if (quantite.signum() == 0) {
            return Optional.empty();
        }
        BigDecimal cout = constat.prixEffectif(commande.prix()).divide(facteurEntrant, DECIMALES_COUT, RoundingMode.HALF_UP);
        return Optional.of(new EntreeRecue(entrante, new EntreeRecue.Quantite(quantite, uniteEntrante), cout, constat.peremption(),
                constat.lot(), constat.lieu()));
    }

    /** Retour au fournisseur, valorisé au prix du livré ; vide si l'article est conforme. */
    public Optional<RetourFournisseur> retour(ConstatArticle constat) {
        return constat.retour().map(rendu -> new RetourFournisseur(denree, nom, rendu,
                constat.prixEffectif(commande.prix())));
    }
}
