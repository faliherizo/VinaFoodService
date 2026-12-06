package ca.vinaitsolution.vinafoodservice.integration.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Aucun module ne reprend ce type de données : son gabarit n'existe pas (404). */
public class TypeRepriseIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "integration.reprise.type-introuvable";

    public TypeRepriseIntrouvable() {
        super(CODE);
    }
}
