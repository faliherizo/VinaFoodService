package ca.vinaitsolution.vinafoodservice.traiteur.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/**
 * Demande absente, d'un autre tenant, d'un site hors de la portée du lecteur ou, pour un résident, d'une autre personne : 404, sans
 * distinction (ADR 0101).
 */
public class DemandeIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "traiteur.demande.introuvable";

    public DemandeIntrouvable() {
        super(CODE);
    }
}
