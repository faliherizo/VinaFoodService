package ca.vinaitsolution.vinafoodservice.commun.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Tenant de la requête en cours, tel que l'établit le jeton validé — jamais un en-tête ni un paramètre (ADR 0004). */
public interface ContexteLocataire {

    /** @throws IllegalStateException hors d'une requête authentifiée, ce que la configuration de sécurité rend impossible */
    LocataireId locataireId();
}
