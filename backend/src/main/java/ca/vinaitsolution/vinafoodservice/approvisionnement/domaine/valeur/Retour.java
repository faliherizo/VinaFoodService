package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.util.Objects;

/**
 * Non-conformité constatée sur un article (EF-40) : le motif (erreur, qualité, substitution inadéquate, péremption — catalogue du
 * tenant) et la quantité rendue au livreur, qui ne sera pas remplacée mais remboursée.
 */
public record Retour(MotifRetourId motif, QuantiteRecue quantite) {

    public Retour {
        Objects.requireNonNull(motif, "motif");
        Objects.requireNonNull(quantite, "quantite");
    }
}
