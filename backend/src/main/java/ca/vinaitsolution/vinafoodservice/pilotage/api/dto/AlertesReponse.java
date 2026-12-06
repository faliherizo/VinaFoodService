package ca.vinaitsolution.vinafoodservice.pilotage.api.dto;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Page d'alertes (EF-47), sites où l'utilisateur en lit, codes des sources indisponibles. */
public record AlertesReponse(PageReponse<AlerteReponse> alertes, List<SitePilotageReponse> sites, List<String> indisponibles) {

    /** Alerte : clé, type, gravité, état, site, objet, échéance, facteurs, lien d'action. */
    public record AlerteReponse(String cle, String type, String gravite, String etat, SiteAlerteReponse site, ObjetAlerteReponse objet,
                                LocalDate echeance, List<FacteurAlerteReponse> facteurs, LienAlerteReponse lien) {
    }

    /** Site de l'alerte. */
    public record SiteAlerteReponse(UUID id, String nom) {
    }

    /** Objet visé : nature (LOT, CONGELATION, SURPLUS, DENREE, PERTES), identifiant et nom. */
    public record ObjetAlerteReponse(String nature, UUID id, String nom) {
    }

    /** Facteur publié : code et valeur écrite (date ISO, nombre ou texte, selon le code). */
    public record FacteurAlerteReponse(String code, String valeur) {
    }

    /** Écran où agir sur l'objet, pour ce site. */
    public record LienAlerteReponse(String ecran, UUID siteId, UUID objetId) {
    }
}
