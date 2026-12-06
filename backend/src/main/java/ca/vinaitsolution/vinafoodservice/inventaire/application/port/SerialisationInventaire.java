package ca.vinaitsolution.vinafoodservice.inventaire.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;

import java.util.function.Supplier;

/**
 * Sérialise les écritures de l'inventaire d'un site (ADR 0124) : la position lue, le mouvement valorisé et ajouté, la prise
 * comptée ou terminée, dans une transaction sous un verrou propre au couple (tenant, site). Une exception annule tout.
 */
public interface SerialisationInventaire {

    /** @throws ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.InventaireOccupe si le verrou n'est pas obtenu à temps */
    <T> T sousVerrou(LocataireId locataire, SiteId site, Supplier<T> traitement);
}
