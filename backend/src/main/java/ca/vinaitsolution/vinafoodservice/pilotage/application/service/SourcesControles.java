package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.application.port.ArticlesRecusPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.BilansMetsPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.DenreesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.PertesStockPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.PrixFacturesPilotage;

import java.util.List;
import java.util.Objects;

/**
 * Sources des contrôles de cohérence entre modules (EF-63, VF-39) : bilans des mets produits, pertes supérieures au stock (et noms des
 * denrées), articles reçus ; prix facturés rapprochés du prix convenu (VF-60) ; et les détecteurs qu'elles alimentent.
 */
public record SourcesControles(BilansMetsPilotage bilans, PertesStockPilotage pertes, DenreesPilotage denrees, Achats achats) {

    /** Sources des achats : articles reçus (approvisionnement) et prix facturés rapprochés du prix convenu (finance, VF-60). */
    public record Achats(ArticlesRecusPilotage articles, PrixFacturesPilotage factures) {

        public Achats {
            Objects.requireNonNull(articles, "articles");
            Objects.requireNonNull(factures, "factures");
        }
    }

    public SourcesControles {
        Objects.requireNonNull(bilans, "bilans");
        Objects.requireNonNull(pertes, "pertes");
        Objects.requireNonNull(denrees, "denrees");
        Objects.requireNonNull(achats, "achats");
    }

    /** Détecteurs des contrôles, dans l'ordre du catalogue des types. */
    public List<DetecteurAnomalies> detecteurs() {
        return List.of(new DetecteurServiSuperieurProduit(bilans), new DetecteurPerteSuperieureStock(pertes, denrees),
                new DetecteurReceptionsExcedentaires(achats.articles()), new DetecteurPrixRecusHorsIntervalle(achats.articles()),
                new DetecteurPrixFacturesHorsConvenu(achats.factures()));
    }
}
