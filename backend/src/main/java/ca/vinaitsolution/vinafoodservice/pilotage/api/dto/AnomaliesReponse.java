package ca.vinaitsolution.vinafoodservice.pilotage.api.dto;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Page d'anomalies de saisie (EF-63), premier jour examiné, nombre d'anomalies à examiner, sites où l'utilisateur en lit, codes des
 * détecteurs indisponibles.
 */
public record AnomaliesReponse(PageReponse<AnomalieReponse> anomalies, LocalDate depuis, long aExaminer, List<SitePilotageReponse> sites,
                               List<String> indisponibles) {

    /**
     * Anomalie : clé, type, gravité, état, site, objet saisi, jour concerné, facteurs (ADR 0104), analyses qu'elle peut fausser,
     * écran où agir.
     */
    public record AnomalieReponse(String cle, String type, String gravite, String etat, SiteAnomalieReponse site,
                                  ObjetAnomalieReponse objet, LocalDate jour, List<FacteurAnomalieReponse> facteurs,
                                  List<String> faussees, LienAnomalieReponse lien) {
    }

    /** Site de l'anomalie. */
    public record SiteAnomalieReponse(UUID id, String nom) {
    }

    /**
     * Objet saisi : nature (PRESENCE, PRODUCTION, COMPTE), clé (celle des traces du journal des saisies, pour en lire l'historique) et
     * nom lisible.
     */
    public record ObjetAnomalieReponse(String nature, String cle, String nom) {
    }

    /** Facteur publié : code et valeur écrite (date ISO, nombre, instant ou texte, selon le code). */
    public record FacteurAnomalieReponse(String code, String valeur) {
    }

    /** Écran où corriger la saisie, pour ce site et ce jour. */
    public record LienAnomalieReponse(String ecran, UUID siteId, LocalDate jour) {
    }
}
