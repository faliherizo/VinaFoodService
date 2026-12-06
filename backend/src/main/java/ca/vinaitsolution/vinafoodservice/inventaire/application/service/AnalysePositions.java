package ca.vinaitsolution.vinafoodservice.inventaire.application.service;

import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.DernierComptageVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PositionDenreeVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PositionVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.AlerteStock;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Ecart;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SeuilEcart;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Positions d'un site rapprochées de leur dernier compte : écart constaté et alerte écrite de chaque denrée. */
public record AnalysePositions(List<PositionVue> positions, Map<UUID, DernierComptageVue> comptages, SeuilEcart seuil) {

    public AnalysePositions {
        positions = List.copyOf(positions);
        comptages = Map.copyOf(comptages);
    }

    public static AnalysePositions de(List<PositionVue> positions, List<DernierComptageVue> comptages, SeuilEcart seuil) {
        return new AnalysePositions(positions, comptages.stream()
                .collect(Collectors.toMap(DernierComptageVue::denreeId, Function.identity())), seuil);
    }

    /** Compte de la dernière prise terminée et son écart au théorique d'alors. */
    public Optional<PositionDenreeVue.ComptageConstate> constate(UUID denree) {
        return Optional.ofNullable(comptages.get(denree)).map(compte -> {
            Ecart ecart = new Ecart(compte.quantite(), compte.theorique());
            return new PositionDenreeVue.ComptageConstate(compte.quantite(), compte.le(), ecart.quantite(), ecart.pourcentage(),
                    ecart.estHorsSeuil(seuil));
        });
    }

    /** Stock négatif d'abord ; sinon écart hors seuil à la dernière prise ; sinon aucune. */
    public Optional<AlerteStock> alerte(PositionVue position) {
        if (position.quantite().signum() < 0) {
            return Optional.of(AlerteStock.STOCK_NEGATIF);
        }
        return constate(position.denreeId()).filter(PositionDenreeVue.ComptageConstate::estHorsSeuil)
                .map(constate -> AlerteStock.ECART_HORS_SEUIL);
    }

    public long nombre(AlerteStock alerte) {
        return positions.stream().filter(position -> alerte(position).filter(alerte::equals).isPresent()).count();
    }

    public BigDecimal valeur() {
        return positions.stream().map(PositionVue::valeur).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public long nombreEnStock() {
        return positions.stream().filter(position -> position.quantite().signum() != 0).count();
    }
}
