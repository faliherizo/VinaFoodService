package ca.vinaitsolution.vinafoodservice.pilotage.api.dto;

import java.util.UUID;

/** Accusé d'une alerte : clé et site de l'alerte, état (VUE ou TRAITEE), motif (exigé pour TRAITEE, 500 caractères au plus). */
public record AccuseAlerteDemande(String cle, UUID siteId, String etat, String motif) {
}
