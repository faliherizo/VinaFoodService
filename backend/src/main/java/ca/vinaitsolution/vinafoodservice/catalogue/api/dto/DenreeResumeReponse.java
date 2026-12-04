package ca.vinaitsolution.vinafoodservice.catalogue.api.dto;

import java.util.List;
import java.util.UUID;

/** Denrée telle que listée (EF-29). */
public record DenreeResumeReponse(UUID id, String code, String nom, UUID categorieId, UUID unitePrincipaleId, int nombreFournisseurs,
                                  List<AllergeneDenreeReponse> allergenes, boolean estActive) {
}
