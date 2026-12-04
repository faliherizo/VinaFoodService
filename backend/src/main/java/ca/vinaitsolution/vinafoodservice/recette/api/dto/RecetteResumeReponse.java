package ca.vinaitsolution.vinafoodservice.recette.api.dto;

import java.util.List;
import java.util.UUID;

/** Ligne du bottin ; portions et allergènes de la version affichée (l'active, sinon le brouillon). */
public record RecetteResumeReponse(UUID id, String nom, UUID typePlatId, String etat, Integer versionActive, Integer versionBrouillon,
                                   int portionsBase, List<AllergenePresenceReponse> allergenes) {
}
