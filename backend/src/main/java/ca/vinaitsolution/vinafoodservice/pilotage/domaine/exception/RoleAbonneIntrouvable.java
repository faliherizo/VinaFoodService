package ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Rôle inconnu ou d'un autre tenant, à qui l'on veut abonner des alertes : 404 (VF-50). */
public class RoleAbonneIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "pilotage.abonnement.role-introuvable";

    public RoleAbonneIntrouvable() {
        super(CODE);
    }
}
