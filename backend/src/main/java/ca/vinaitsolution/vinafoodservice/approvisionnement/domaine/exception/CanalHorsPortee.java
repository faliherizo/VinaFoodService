package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.AccesInterdit;

/** Le canal d'envoi d'un fournisseur se règle pour tout le tenant : une permission limitée à des sites ne suffit pas (403). */
public class CanalHorsPortee extends AccesInterdit {

    public static final String CODE = "approvisionnement.canal.hors-portee";

    public CanalHorsPortee() {
        super(CODE);
    }
}
