package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.inventaire.adaptateur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.StocksDisponibles;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Set;

/**
 * Stock disponible en attendant le module inventaire (VF-11, ADR 0122) : aucun stock n'est connu, chaque denrée compte pour zéro, et
 * l'écran le dit (facteur « stock non tenu »). Cet adaptateur sera remplacé par la lecture de l'inventaire théorique du site.
 */
@Component
public class StocksDisponiblesAdaptateur implements StocksDisponibles {

    @Override
    public boolean estTenu() {
        return false;
    }

    @Override
    public Map<DenreeId, BigDecimal> disponibles(LocataireId locataire, SiteId site, Set<DenreeId> denrees) {
        return Map.of();
    }
}
