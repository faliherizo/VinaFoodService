package ca.vinaitsolution.vinafoodservice.pilotage.api.dto;

import java.util.List;
import java.util.UUID;

/** Remplacement complet des cibles d'un abonnement aux alertes (VF-50) ; liste vide ou absente : désabonnement. */
public record AbonnementAlertesDemande(List<Cible> cibles) {

    /** Cible demandée : site (absent : tous les sites) et type d'alerte. */
    public record Cible(UUID siteId, String type) {
    }
}
