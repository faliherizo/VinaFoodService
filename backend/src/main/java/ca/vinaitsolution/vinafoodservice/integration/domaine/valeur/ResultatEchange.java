package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

/** Issue d'un échange : réussi, échoué (réseau, délai, réponse du fournisseur) ou refusé à l'entrée (authentification, schéma). */
public enum ResultatEchange {
    SUCCES,
    ECHEC,
    REFUSE
}
