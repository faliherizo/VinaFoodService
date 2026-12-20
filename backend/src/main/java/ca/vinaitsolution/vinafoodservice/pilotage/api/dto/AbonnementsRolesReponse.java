package ca.vinaitsolution.vinafoodservice.pilotage.api.dto;

import java.util.List;
import java.util.UUID;

/** Rôles du tenant et leurs cibles d'abonnement aux alertes, sites du tenant (VF-50). */
public record AbonnementsRolesReponse(List<RoleAbonneReponse> roles, List<SitePilotageReponse> sites) {

    /** Rôle du tenant : identifiant, nom, cibles. */
    public record RoleAbonneReponse(UUID id, String nom, List<CibleAbonnementReponse> cibles) {
    }
}
