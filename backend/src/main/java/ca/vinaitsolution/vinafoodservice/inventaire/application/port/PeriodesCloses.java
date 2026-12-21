package ca.vinaitsolution.vinafoodservice.inventaire.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.time.LocalDate;

/**
 * Périodes que le tenant tient pour closes (VF-64) : l'inventaire n'y date aucune ouverture. Le port appartient à l'inventaire et
 * le module qui règle la clôture l'implémente (pilotage, ADR 0167) : pilotage lit déjà l'inventaire, l'inverse formerait un cycle.
 */
@FunctionalInterface
public interface PeriodesCloses {

    /** La période du jour est-elle close à la date {@code aujourdhui} ? Faux si le tenant ne règle aucune clôture. */
    boolean estClose(LocataireId locataire, LocalDate jour, LocalDate aujourdhui);
}
