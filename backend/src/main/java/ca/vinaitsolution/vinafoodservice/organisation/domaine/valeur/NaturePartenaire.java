package ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Arrays;

/**
 * Nature d'une organisation partenaire : valeur du domaine, et non référentiel du tenant, parce qu'elle détermine la portée
 * d'accès de ses utilisateurs (ADR 0101).
 */
public enum NaturePartenaire {
    /** Entreprise de services alimentaires : affectée à des sites, ses utilisateurs n'en voient que les données. */
    PRESTATAIRE,
    /** Entreprise qui vend les denrées : ne dessert aucun site par affectation. */
    FOURNISSEUR;

    static final String INVALIDE = "organisation.partenaire.nature-invalide";

    /** @throws ValidationEchouee sur le champ {@code nature} si le texte ne nomme aucune nature */
    public static NaturePartenaire lire(String texte) {
        return Arrays.stream(values()).filter(nature -> nature.name().equals(texte)).findFirst()
                .orElseThrow(() -> ValidationEchouee.surLeChamp("nature", INVALIDE));
    }

    public boolean dessertDesSites() {
        return this == PRESTATAIRE;
    }
}
