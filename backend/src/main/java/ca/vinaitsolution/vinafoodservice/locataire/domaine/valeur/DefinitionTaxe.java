package ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Objects;

/** Contenu modifiable d'une taxe : libellé imprimé, taux, rang d'application et état (MT-10 c, règle 2). */
public record DefinitionTaxe(String libelle, Taux taux, int ordre, boolean estActive) {

    static final String LIBELLE_INVALIDE = "locataire.taxe.libelle-invalide";
    static final String ORDRE_INVALIDE = "locataire.taxe.ordre-invalide";
    private static final int LIBELLE_MINIMAL = 2;
    private static final int LIBELLE_MAXIMAL = 100;
    private static final int ORDRE_MAXIMAL = 999;

    public DefinitionTaxe {
        Objects.requireNonNull(taux, "taux");
        if (libelle == null || libelle.strip().length() < LIBELLE_MINIMAL || libelle.length() > LIBELLE_MAXIMAL) {
            throw ValidationEchouee.surLeChamp("libelle", LIBELLE_INVALIDE);
        }
        if (ordre < 0 || ordre > ORDRE_MAXIMAL) {
            throw ValidationEchouee.surLeChamp("ordre", ORDRE_INVALIDE);
        }
        libelle = libelle.strip();
    }
}
