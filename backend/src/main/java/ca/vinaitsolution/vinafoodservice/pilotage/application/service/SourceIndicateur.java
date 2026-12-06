package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.MesureIndicateur;

/**
 * Calcul d'un indicateur à partir des lectures publiées d'un module (ADR 0141) : une source par indicateur, inscrite dans le
 * registre de l'assemblage ; ajouter un indicateur, c'est ajouter une source, sans toucher les autres.
 */
@FunctionalInterface
public interface SourceIndicateur {

    /** @throws RuntimeException si la lecture échoue ou dépasse sa borne : l'indicateur est alors annoncé indisponible */
    MesureIndicateur mesurer(DemandeMesure demande);
}
