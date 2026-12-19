package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.application.port.ArticlesRecusPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.BilansMetsPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.DenreesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.PertesStockPilotage;

import java.util.List;
import java.util.Objects;

/**
 * Sources des contrôles de cohérence entre modules (EF-63, VF-39) : bilans des mets produits, pertes supérieures au stock (et noms des
 * denrées), articles reçus ; et les détecteurs qu'elles alimentent.
 */
public record SourcesControles(BilansMetsPilotage bilans, PertesStockPilotage pertes, DenreesPilotage denrees,
                               ArticlesRecusPilotage articles) {

    public SourcesControles {
        Objects.requireNonNull(bilans, "bilans");
        Objects.requireNonNull(pertes, "pertes");
        Objects.requireNonNull(denrees, "denrees");
        Objects.requireNonNull(articles, "articles");
    }

    /** Détecteurs des contrôles, dans l'ordre du catalogue des types. */
    public List<DetecteurAnomalies> detecteurs() {
        return List.of(new DetecteurServiSuperieurProduit(bilans), new DetecteurPerteSuperieureStock(pertes, denrees),
                new DetecteurReceptionsExcedentaires(articles), new DetecteurPrixRecusHorsIntervalle(articles));
    }
}
