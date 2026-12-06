package ca.vinaitsolution.vinafoodservice.approvisionnement.application.port;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Set;

/**
 * Stock disponible au site, par denrée et en unité principale (couche anticorruption vers le module inventaire, VF-11) ; une denrée
 * absente compte pour zéro. Tant que l'inventaire n'existe pas, l'adaptateur ne rend rien (point ouvert de VF-09, ADR 0122).
 */
public interface StocksDisponibles {

    /** Le stock est-il tenu ? Faux tant que l'inventaire n'existe pas : l'écran dit alors que le stock n'est pas retranché. */
    boolean estTenu();

    Map<DenreeId, BigDecimal> disponibles(LocataireId locataire, SiteId site, Set<DenreeId> denrees);
}
