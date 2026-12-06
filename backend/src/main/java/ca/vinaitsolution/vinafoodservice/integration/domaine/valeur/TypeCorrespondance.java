package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.CorrespondanceAbsente;

/**
 * Nature d'une correspondance tenue par le tenant entre un code du système comptable et un identifiant interne (VF-27) : centre de
 * coûts ↔ site, fournisseur comptable ↔ organisation partenaire fournisseur, article comptable ↔ denrée. Chacune nomme le code d'erreur
 * de son absence.
 */
public enum TypeCorrespondance {
    CENTRE_COUTS(CorrespondanceAbsente.CENTRE_COUTS),
    FOURNISSEUR(CorrespondanceAbsente.FOURNISSEUR),
    ARTICLE(CorrespondanceAbsente.ARTICLE);

    private final String absence;

    TypeCorrespondance(String absence) {
        this.absence = absence;
    }

    /** Code de l'erreur levée quand un code ou un objet de cette nature n'a pas de correspondance. */
    public String absence() {
        return absence;
    }
}
