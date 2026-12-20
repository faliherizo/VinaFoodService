package ca.vinaitsolution.vinafoodservice.pilotage.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresSaisiesPilotage;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Valorisation de l'inventaire de plusieurs sites, lue en une fois (couche anticorruption vers l'inventaire, VF-51) : valeur théorique
 * à un instant (somme des valeurs figées au coût moyen pondéré, ADR 0124) et valeur des denrées consommées entre deux instants.
 * Un site sans mouvement est absent.
 */
public interface ValorisationInventairePilotage {

    @LectureComposeeBornee(borne = "≤ 200 sites ; une requête agrégée, une ligne par site")
    Map<UUID, BigDecimal> valeurs(LocataireId locataire, Set<UUID> sites, Instant jusqua);

    @LectureComposeeBornee(borne = "≤ 200 sites ; une requête agrégée, une ligne par site")
    Map<UUID, BigDecimal> consommations(LocataireId locataire, CriteresSaisiesPilotage criteres);
}
