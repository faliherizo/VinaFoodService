package ca.vinaitsolution.vinafoodservice.configuration.api.dto;

import java.util.UUID;

/** Rôle du tenant qu'on peut rattacher à un profil du tableau de bord (VF-52). */
public record RoleTableauReponse(UUID id, String nom) {
}
