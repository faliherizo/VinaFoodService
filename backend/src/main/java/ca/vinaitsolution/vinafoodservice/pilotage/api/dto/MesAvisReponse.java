package ca.vinaitsolution.vinafoodservice.pilotage.api.dto;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;

import java.time.Instant;
import java.util.UUID;

/** Page de mes avis d'alertes et nombre de non lus (VF-50). Aucun facteur, aucun objet, aucune donnée personnelle. */
public record MesAvisReponse(PageReponse<AvisReponse> avis, long nonLus) {

    /** Avis : type et site de l'alerte, lien vers la liste filtrée, instant d'émission, lu ou non. */
    public record AvisReponse(UUID id, String type, UUID siteId, String nomSite, String lien, Instant emisLe, boolean lu) {
    }
}
