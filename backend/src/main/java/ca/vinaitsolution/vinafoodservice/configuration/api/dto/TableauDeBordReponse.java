package ca.vinaitsolution.vinafoodservice.configuration.api.dto;

import java.util.List;

/**
 * Composition par défaut du tableau de bord : retenus dans l'ordre, disponibles, provenance (défaut du code) ; profils du tenant
 * dans l'ordre de choix et rôles du tenant (VF-52).
 */
public record TableauDeBordReponse(List<String> indicateurs, List<String> disponibles, boolean estParDefaut,
                                   List<ProfilTableauReponse> profils, List<RoleTableauReponse> roles) {
}
