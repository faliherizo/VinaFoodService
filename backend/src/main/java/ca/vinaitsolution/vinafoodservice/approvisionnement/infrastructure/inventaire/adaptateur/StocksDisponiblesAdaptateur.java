package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.inventaire.adaptateur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.StocksDisponibles;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.commun.application.port.StocksInventaire;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Stock disponible lu de l'inventaire théorique du site (VF-11, EF-33) par le port commun qu'il publie (ADR 0130). Un théorique négatif
 * (sorties saisies avant l'entrée) ne s'ajoute pas au besoin : il compte pour zéro.
 */
@Component
public class StocksDisponiblesAdaptateur implements StocksDisponibles {

    private final StocksInventaire inventaire;

    public StocksDisponiblesAdaptateur(StocksInventaire inventaire) {
        this.inventaire = inventaire;
    }

    @Override
    public boolean estTenu() {
        return true;
    }

    @Override
    public Map<DenreeId, BigDecimal> disponibles(LocataireId locataire, SiteId site, Set<DenreeId> denrees) {
        if (denrees.isEmpty()) {
            return Map.of();
        }
        return inventaire.stocks(locataire, site.valeur().toString(), denrees.stream().map(DenreeId::valeur).collect(Collectors.toSet()))
                .entrySet().stream().collect(Collectors.toMap(stock -> new DenreeId(stock.getKey()), stock -> stock.getValue().max(BigDecimal.ZERO)));
    }
}
