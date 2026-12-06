package ca.vinaitsolution.vinafoodservice.integration.application.port;

import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ContenuAvis;

/** Corps JSON d'un avis de livraison, lu comme des données et validé contre son schéma aux frontières (OWASP API8). */
public interface LectureAvisLivraison {

    /** @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee si le corps est illisible ou hors schéma */
    ContenuAvis lire(byte[] corps);
}
