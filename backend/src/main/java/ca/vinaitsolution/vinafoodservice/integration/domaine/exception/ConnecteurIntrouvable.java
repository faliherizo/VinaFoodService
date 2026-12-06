package ca.vinaitsolution.vinafoodservice.integration.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Aucun connecteur réglé pour ce fournisseur, ou fournisseur d'un autre tenant : 404. */
public class ConnecteurIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "integration.echanges.connecteur-introuvable";

    public ConnecteurIntrouvable() {
        super(CODE);
    }
}
