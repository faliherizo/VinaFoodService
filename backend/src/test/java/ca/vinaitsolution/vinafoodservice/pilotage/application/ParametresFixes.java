package ca.vinaitsolution.vinafoodservice.pilotage.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.ParametresAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.NiveauCritique;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.ReglageAlerte;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Paramètres d'alertes d'essai à la version 1 : réglages donnés, niveaux critiques de tous les sites. */
final class ParametresFixes {

    private ParametresFixes() {
    }

    static ParametresAlertes avec(LocataireId locataire, List<ReglageAlerte> reglages, Map<UUID, String> niveaux) {
        ParametresAlertes parametres = ParametresAlertes.parDefaut(locataire);
        parametres.remplacer(ParametresAlertes.Configuration.saisie(reglages, niveaux.entrySet().stream()
                        .map(niveau -> new NiveauCritique(niveau.getKey(), Optional.empty(), new BigDecimal(niveau.getValue()))).toList()),
                new Modification(VersionAgregat.INITIALE, new Acteur("pilote"), Instant.parse("2026-12-01T12:00:00Z")));
        return parametres;
    }
}
