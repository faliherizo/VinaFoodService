package ca.vinaitsolution.vinafoodservice.locataire.api.dto;

import java.util.List;
import java.util.UUID;

/** Offre du catalogue (MT-10 b) et son tarif (MT-10 c) ; plafond nul : aucune limite. */
public record OffreReponse(UUID id, String code, String nom, List<String> modulesInclus, List<String> modulesOptionnels,
                           int licencesIncluses, Integer plafondLicences, TarifReponse tarif) {
}
