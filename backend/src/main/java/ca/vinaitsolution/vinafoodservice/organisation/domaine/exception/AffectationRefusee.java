package ca.vinaitsolution.vinafoodservice.organisation.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/** Règle d'affectation enfreinte ; le code dit laquelle. */
public class AffectationRefusee extends RegleMetierViolee {

    /** Seul un prestataire dessert des sites. */
    public static final String FOURNISSEUR = "organisation.affectation.fournisseur";
    /** Le site n'est pas actif au premier jour de l'affectation. */
    public static final String SITE_INACTIF = "organisation.affectation.site-inactif";
    /** Le site ferme avant la fin de l'affectation, ou l'affectation est sans fin sur un site dont la fermeture est fixée. */
    public static final String APRES_FERMETURE = "organisation.affectation.apres-fermeture";

    /** L'affectation est déjà terminée. */
    public static final String TERMINEE = "organisation.affectation.terminee";
    /** La fin doit suivre le début de l'affectation. */
    public static final String FIN_INVALIDE = "organisation.affectation.fin-invalide";

    public AffectationRefusee(String code) {
        super(code);
    }
}
