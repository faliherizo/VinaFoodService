package ca.vinaitsolution.vinafoodservice.identite.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Un utilisateur de plus porterait les licences actives du tenant au-delà du plafond de son offre (MT-10 b, règle 5). */
public class PlafondLicencesAtteint extends ConflitMetier {

    public static final String CODE = "identite.licences.plafond-atteint";

    public PlafondLicencesAtteint() {
        super(CODE);
    }
}
