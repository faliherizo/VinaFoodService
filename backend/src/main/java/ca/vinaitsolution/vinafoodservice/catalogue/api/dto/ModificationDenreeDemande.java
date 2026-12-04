package ca.vinaitsolution.vinafoodservice.catalogue.api.dto;

import java.util.List;
import java.util.UUID;

/** Fiche d'une denrée : code, nom, catégorie et allergènes déclarés (la liste remplace la précédente). */
public record ModificationDenreeDemande(String code, String nom, UUID categorieId, List<AllergeneDemande> allergenes) {
}
