package ca.vinaitsolution.vinafoodservice.approvisionnement.application.port;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PeriodeBesoins;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.Set;

/**
 * Quantités commandées au site et pas encore reçues, par denrée et en unité principale (EF-36) : les commandes envoyées dont la
 * livraison prévue tombe entre aujourd'hui et la fin de la période et dont la réception n'est pas attestée (VF-10, ADR 0130) ; une
 * commande dont la livraison est passée est réputée reçue (ADR 0122).
 */
public interface QuantitesEnAttente {

    Map<DenreeId, BigDecimal> enAttente(LocataireId locataire, SiteId site, Set<DenreeId> denrees, Echeance echeance);

    /** Premier et dernier jour de livraison retenus : aujourd'hui et la fin de la période. */
    record Echeance(LocalDate aujourdhui, PeriodeBesoins periode) {
    }
}
