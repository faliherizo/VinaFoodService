package ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Site hors de la portée de la permission, inconnu ou d'un autre tenant : 404, sans distinction (ADR 0101). */
public class SiteInventaireIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "inventaire.site.introuvable";

    public SiteInventaireIntrouvable() {
        super(CODE);
    }
}
