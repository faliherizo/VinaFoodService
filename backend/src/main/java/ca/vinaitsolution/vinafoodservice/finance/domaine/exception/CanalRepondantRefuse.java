package ca.vinaitsolution.vinafoodservice.finance.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.AccesInterdit;

/** Le tenant n'admet pas les réponses aux demandes par le canal de l'appelant (paramètre {@code reponseDemandes}, ADR 0174) : 403. */
public class CanalRepondantRefuse extends AccesInterdit {

    public static final String CODE = "finance.demande.canal-refuse";

    public CanalRepondantRefuse() {
        super(CODE);
    }
}
