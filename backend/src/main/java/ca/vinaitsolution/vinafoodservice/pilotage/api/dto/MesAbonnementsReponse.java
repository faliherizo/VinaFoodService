package ca.vinaitsolution.vinafoodservice.pilotage.api.dto;

import java.util.List;
import java.util.UUID;

/** Mes cibles d'abonnement et, pour chaque site lisible, les types d'alerte que je peux y suivre (VF-50). */
public record MesAbonnementsReponse(List<CibleAbonnementReponse> cibles, List<SiteAbonnableReponse> sites) {

    /** Site lisible et types suivis, dans l'ordre du catalogue des types. */
    public record SiteAbonnableReponse(UUID id, String nom, List<String> types) {
    }
}
