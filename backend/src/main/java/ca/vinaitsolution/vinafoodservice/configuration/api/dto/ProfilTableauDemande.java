package ca.vinaitsolution.vinafoodservice.configuration.api.dto;

import java.util.List;

/** Profil du tableau de bord demandé (VF-52) : nom, priorité (1 la plus forte), rôles du tenant et indicateurs, dans l'ordre. */
public record ProfilTableauDemande(String nom, Integer priorite, List<String> roles, List<String> indicateurs) {
}
