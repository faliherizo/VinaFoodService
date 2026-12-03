package ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur;

import java.util.Objects;

/** Taxe active telle qu'elle s'applique au calcul : code, libellé imprimé, taux. */
public record TaxeAppliquee(String code, String libelle, Taux taux) {

    public TaxeAppliquee {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(libelle, "libelle");
        Objects.requireNonNull(taux, "taux");
    }
}
