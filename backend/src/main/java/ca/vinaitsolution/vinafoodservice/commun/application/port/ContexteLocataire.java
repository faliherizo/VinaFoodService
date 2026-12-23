package ca.vinaitsolution.vinafoodservice.commun.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Tenant de la requête en cours, tel que l'établit le jeton validé — jamais un en-tête ni un paramètre (ADR 0004). */
public interface ContexteLocataire {

    /** Code du refus d'une session sans tenant (jeton de la plateforme, ADR 0011) : rendu en 403, comme tout accès refusé. */
    String SANS_TENANT = "commun.securite.acces-refuse";

    /**
     * @throws IllegalStateException hors d'une requête authentifiée, ce que la configuration de sécurité rend impossible
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.AccesInterdit ({@link #SANS_TENANT}) pour une session
     *         sans tenant (VF-84)
     */
    LocataireId locataireId();
}
