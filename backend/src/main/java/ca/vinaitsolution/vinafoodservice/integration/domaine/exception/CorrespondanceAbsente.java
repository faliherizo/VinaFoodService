package ca.vinaitsolution.vinafoodservice.integration.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/**
 * Un code comptable (ou un objet interne) n'a pas de correspondance dans le tenant (VF-27) : la ligne entrante est mise en quarantaine,
 * l'envoi sortant échoue et se reprend ; jamais deviné. Le code nomme la nature manquante.
 */
public class CorrespondanceAbsente extends RegleMetierViolee {

    public static final String CENTRE_COUTS = "integration.comptable.centre-couts-inconnu";
    public static final String FOURNISSEUR = "integration.comptable.fournisseur-inconnu";
    public static final String ARTICLE = "integration.comptable.article-inconnu";

    /** @param code l'un de {@link #CENTRE_COUTS}, {@link #FOURNISSEUR}, {@link #ARTICLE} (rendu par le type de correspondance) */
    public CorrespondanceAbsente(String code) {
        super(code);
    }
}
