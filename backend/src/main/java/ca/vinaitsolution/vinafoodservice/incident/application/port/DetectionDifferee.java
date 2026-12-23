package ca.vinaitsolution.vinafoodservice.incident.application.port;

import ca.vinaitsolution.vinafoodservice.incident.application.commande.DetecterAccesAnormalCommande;

/**
 * Détection d'accès anormal confiée hors de la requête (ADR 0196) : l'appelant n'en attend ni la durée ni l'issue ; un signal qui ne
 * peut être pris en charge est abandonné, l'entrée restant au journal des accès.
 */
public interface DetectionDifferee {

    void confier(DetecterAccesAnormalCommande commande);
}
