package ca.vinaitsolution.vinafoodservice.approvisionnement.application.port;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Set;

/**
 * Stock disponible au site, par denrée et en unité principale (couche anticorruption vers l'inventaire théorique, VF-11, ADR 0130) ;
 * une denrée absente compte pour zéro.
 */
public interface StocksDisponibles {

    /** Le stock est-il tenu ? Faux pour un adaptateur sans inventaire : l'écran dit alors que le stock n'est pas retranché. */
    boolean estTenu();

    Map<DenreeId, BigDecimal> disponibles(LocataireId locataire, SiteId site, Set<DenreeId> denrees);
}
