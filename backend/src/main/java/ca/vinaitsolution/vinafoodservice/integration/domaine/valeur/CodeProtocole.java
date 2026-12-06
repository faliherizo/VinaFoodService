package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/**
 * Stratégie d'échange choisie par le tenant pour un fournisseur (ADR 0157) : un code court, minuscules, chiffres et traits d'union. Le
 * code ne nomme aucun fournisseur ; l'application vérifie qu'une stratégie de ce code est offerte.
 */
public record CodeProtocole(String code) {

    public static final String INVALIDE = "integration.echanges.protocole-invalide";

    public CodeProtocole {
        if (code == null || !code.matches("[a-z][a-z0-9-]{1,29}")) {
            throw ValidationEchouee.surLeChamp("protocole", INVALIDE);
        }
    }
}
