package ca.vinaitsolution.vinafoodservice.audit.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Trace du journal des saisies (EF-62) : nature, objet, site, jour concerné, valeur, contenu saisi, instant ; l'auteur nommé (si le
 * lecteur l'identifie) ou réduit à ses rôles.
 */
public record TraceSaisieReponse(UUID id, String nature, String objet, UUID siteId, LocalDate jour, BigDecimal valeur,
                                 Map<String, String> contenu, Instant saisieLe, AuteurSaisieReponse auteur) {

    /** Auteur : nom affiché (absent si non identifié) et rôles portés (vides s'il est nommé). */
    public record AuteurSaisieReponse(String nom, List<String> roles) {
    }
}
