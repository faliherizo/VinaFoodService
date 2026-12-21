package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.enregistrement;

import java.util.UUID;

/** Accès fonctionnel d'un tenant : modules désactivés (vide : tous actifs) et offre souscrite (nulle : aucune). */
public record AccesFonctionnelEnregistrement(String[] modulesInactifs, UUID offre) {
}
