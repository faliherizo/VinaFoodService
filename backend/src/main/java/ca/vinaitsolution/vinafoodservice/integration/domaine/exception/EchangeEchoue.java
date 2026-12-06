package ca.vinaitsolution.vinafoodservice.integration.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/**
 * Échange sortant échoué (VF-28) : délai dépassé, réseau, adresse refusée, secret absent, réponse refusée ou illisible, disjoncteur
 * ouvert. Le code est stable et consigné au journal ; il ne reprend jamais le message du fournisseur.
 */
public class EchangeEchoue extends RegleMetierViolee {

    public static final String DELAI = "integration.echanges.delai-depasse";
    public static final String RESEAU = "integration.echanges.reseau";
    public static final String ADRESSE_REFUSEE = "integration.echanges.adresse-refusee";
    public static final String SECRET_ABSENT = "integration.echanges.secret-absent";
    public static final String REFUS_FOURNISSEUR = "integration.echanges.refus-fournisseur";
    public static final String REPONSE_ILLISIBLE = "integration.echanges.reponse-illisible";
    public static final String DISJONCTEUR = "integration.echanges.disjoncteur-ouvert";
    /** Le système comptable a refusé la demande (VF-27). */
    public static final String REFUS_COMPTABLE = "integration.comptable.refus-systeme";
    /** Le serveur d'autorisation ou le système comptable a refusé l'identité du client (VF-27). */
    public static final String AUTHENTIFICATION_REFUSEE = "integration.comptable.authentification-refusee";

    public EchangeEchoue(String code) {
        super(code);
    }
}
