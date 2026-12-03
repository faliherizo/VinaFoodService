package ca.vinaitsolution.vinafoodservice.identite.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/**
 * Délai d'inactivité et, au besoin, durée absolue d'une session, saisis par l'administrateur des accès, en minutes. Une durée absolue
 * non fournie conserve celle du tenant ; fournie sans valeur, elle s'en remet à la plateforme (ADR 0044).
 */
public record DefinirParametresSessionCommande(LocataireId locataire, Integer inactiviteMinutes, Integer dureeAbsolueMinutes,
                                               boolean estDureeAbsolueFournie) {

    /** Jeu complet : la durée absolue saisie remplace celle du tenant ({@code null} : celle de la plateforme). */
    public DefinirParametresSessionCommande(LocataireId locataire, Integer inactiviteMinutes, Integer dureeAbsolueMinutes) {
        this(locataire, inactiviteMinutes, dureeAbsolueMinutes, true);
    }
}
