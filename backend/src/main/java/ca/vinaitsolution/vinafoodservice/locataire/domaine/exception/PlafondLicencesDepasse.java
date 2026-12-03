package ca.vinaitsolution.vinafoodservice.locataire.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Le tenant a déjà plus de licences actives que le plafond de l'offre qu'on veut lui attribuer (MT-10 b, règle 3). */
public class PlafondLicencesDepasse extends ConflitMetier {

    public static final String CODE = "locataire.offre.plafond-depasse";

    public PlafondLicencesDepasse() {
        super(CODE);
    }
}
