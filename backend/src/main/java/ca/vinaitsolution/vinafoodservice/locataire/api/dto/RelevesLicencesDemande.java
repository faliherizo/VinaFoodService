package ca.vinaitsolution.vinafoodservice.locataire.api.dto;

import java.time.LocalDate;

/** Filtres de l'historique des licences (paramètres de requête) : premier et dernier jour inclus, facultatifs ; page et taille. */
public record RelevesLicencesDemande(LocalDate du, LocalDate au, Integer page, Integer taille) {
}
