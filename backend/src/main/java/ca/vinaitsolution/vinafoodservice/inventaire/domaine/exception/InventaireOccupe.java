package ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Le verrou des écritures du site n'a pas été obtenu dans le délai : réessayer (409). */
public class InventaireOccupe extends ConflitMetier {

    public static final String CODE = "inventaire.site.occupe";

    public InventaireOccupe() {
        super(CODE);
    }
}
