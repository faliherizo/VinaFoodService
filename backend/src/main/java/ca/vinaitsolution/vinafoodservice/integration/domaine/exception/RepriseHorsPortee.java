package ca.vinaitsolution.vinafoodservice.integration.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.AccesInterdit;

/**
 * La reprise écrit dans tout le tenant (catalogue, prix, bottin, inventaire de chaque site) : elle est refusée à qui ne détient sa
 * permission que sur certains sites (prestataire, fournisseur) : 403, échec fermé (ADR 0107).
 */
public class RepriseHorsPortee extends AccesInterdit {

    public static final String CODE = "integration.reprise.portee-refusee";

    public RepriseHorsPortee() {
        super(CODE);
    }
}
