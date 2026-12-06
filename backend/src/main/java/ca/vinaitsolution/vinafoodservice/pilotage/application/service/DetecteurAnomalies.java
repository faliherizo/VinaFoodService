package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Anomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAnomalie;

import java.util.List;
import java.util.Set;

/**
 * Détection d'un type d'anomalie à un site, à partir des lectures publiées des modules (EF-63, ADR 0155) : un détecteur par source et
 * par type, inscrit au registre de l'assemblage ; ajouter un contrôle, c'est ajouter un détecteur, sans toucher les autres. Un
 * détecteur ne compte un site que si l'utilisateur y détient, en plus de la lecture des anomalies, toutes ses permissions.
 */
public interface DetecteurAnomalies {

    /** Lecture des présences réelles. */
    String LECTURE_PREVISION = "prevision.lire";
    /** Lecture de la production : portions servies. */
    String LECTURE_PRODUCTION = "production.lire";

    /** Code stable du détecteur, publié quand il est indisponible. */
    String code();

    TypeAnomalie type();

    Set<String> permissions();

    /** @throws RuntimeException si la lecture échoue : le détecteur est alors annoncé indisponible, les autres restent servis */
    List<Anomalie> detecter(ContexteDetection contexte);
}
