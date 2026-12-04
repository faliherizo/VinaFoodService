package ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/** Motif du rejet d'un prix en quarantaine : de 3 à 200 caractères, espaces de bord retirés. */
public record MotifRejet(String valeur) {

    static final String INVALIDE = "tarification.ligne.motif-invalide";

    public MotifRejet {
        String nettoye = valeur == null ? "" : valeur.strip();
        if (nettoye.length() < 3 || nettoye.length() > 200) {
            throw ValidationEchouee.surLeChamp("motif", INVALIDE);
        }
        valeur = nettoye;
    }
}
