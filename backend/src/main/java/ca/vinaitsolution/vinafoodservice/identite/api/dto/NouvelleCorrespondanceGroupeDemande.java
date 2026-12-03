package ca.vinaitsolution.vinafoodservice.identite.api.dto;

import java.util.UUID;

/** Un groupe de l'annuaire (DN) donnera ce rôle. */
public record NouvelleCorrespondanceGroupeDemande(String groupe, UUID roleId) {
}
