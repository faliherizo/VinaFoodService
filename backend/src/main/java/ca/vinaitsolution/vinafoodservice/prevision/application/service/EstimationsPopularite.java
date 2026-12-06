package ca.vinaitsolution.vinafoodservice.prevision.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.ParametresPopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.politique.PolitiquePopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.politique.PolitiquesPopularite;

import java.util.Objects;

/**
 * Ce qu'une lecture de popularité réunit (VF-17) : les sources, les stratégies offertes et l'horloge ; les paramètres du tenant
 * (ceux par défaut s'il n'en a pas enregistré) et la stratégie qu'ils choisissent.
 */
public record EstimationsPopularite(SourcesPopularite sources, PolitiquesPopularite strategies, Horloge horloge) {

    public EstimationsPopularite {
        Objects.requireNonNull(sources, "sources");
        Objects.requireNonNull(strategies, "strategies");
        Objects.requireNonNull(horloge, "horloge");
    }

    public ParametresPopularite parametres(LocataireId locataire) {
        return sources.parametres().charger(locataire).orElseGet(() -> ParametresPopularite.parDefaut(locataire));
    }

    public PolitiquePopularite strategie(ParametresPopularite parametres) {
        return strategies.strategie(parametres.reglage().strategie());
    }
}
