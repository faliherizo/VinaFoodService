package ca.vinaitsolution.vinafoodservice.finance.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Demande de crédit ou de charge absente, d'un autre tenant, hors portée, ou brouillon lu par un fournisseur : 404. */
public class DemandeIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "finance.demande.introuvable";

    public DemandeIntrouvable() {
        super(CODE);
    }
}
