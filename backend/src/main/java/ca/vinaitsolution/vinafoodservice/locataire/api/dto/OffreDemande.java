package ca.vinaitsolution.vinafoodservice.locataire.api.dto;

import java.util.List;

/** Offre saisie dans la console (MT-10 b) ; le code n'est lu qu'à la création ; plafond absent : aucune limite. */
public record OffreDemande(String code, String nom, List<String> modulesInclus, List<String> modulesOptionnels,
                           Integer licencesIncluses, Integer plafondLicences) {
}
