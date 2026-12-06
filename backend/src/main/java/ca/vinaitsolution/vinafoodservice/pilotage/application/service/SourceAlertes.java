package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Alerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAlerte;

import java.util.List;
import java.util.Set;

/**
 * Calcul des alertes d'un type à un site, à partir des lectures publiées d'un module (EF-47, ADR 0149) : une source par module et
 * par type, inscrite au registre de l'assemblage ; ajouter une alerte, c'est ajouter une source, sans toucher les autres. Une source
 * ne compte un site que si l'utilisateur y détient toutes ses permissions de lecture.
 */
public interface SourceAlertes {

    /** Lecture de l'inventaire : lots, registre de congélation, positions. */
    String LECTURE_INVENTAIRE = "inventaire.lire";
    /** Lecture de la production : surplus, portions servies et pertes. */
    String LECTURE_PRODUCTION = "production.lire";

    /** Code stable de la source, publié quand elle est indisponible. */
    String code();

    TypeAlerte type();

    Set<String> permissions();

    /** @throws RuntimeException si la lecture échoue : la source est alors annoncée indisponible, les autres restent servies */
    List<Alerte> alertes(ContexteAlertes contexte);
}
