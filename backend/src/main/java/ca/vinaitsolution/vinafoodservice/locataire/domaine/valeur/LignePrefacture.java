package ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur;

import java.util.Objects;

/** Ligne de préfacture : nature, référence (code de l'offre ou du module), quantité, prix unitaire et montant. */
public record LignePrefacture(TypeLigne type, String reference, long quantite, Montant prixUnitaire, Montant montant) {

    public LignePrefacture {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(reference, "reference");
        Objects.requireNonNull(prixUnitaire, "prixUnitaire");
        Objects.requireNonNull(montant, "montant");
    }

    public static LignePrefacture de(TypeLigne type, String reference, long quantite, Montant prixUnitaire) {
        return new LignePrefacture(type, reference, quantite, prixUnitaire, prixUnitaire.fois(quantite));
    }
}
