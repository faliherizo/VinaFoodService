package ca.vinaitsolution.vinafoodservice.traiteur.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.DemandeId;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.SiteId;

import java.math.BigDecimal;

/**
 * Valeur des denrées que l'inventaire du site a sorties pour une demande servie (couche anticorruption vers le port publié de
 * l'inventaire, ADR 0176) : positive ou nulle, dans la devise de tenue ; nulle si rien n'a été sorti.
 */
public interface SortiesInventaireTraiteur {

    /** {@code articles} : nombre d'articles de la proposition servie (rangs 0 à articles − 1). */
    BigDecimal valeur(LocataireId locataire, SiteId site, DemandeId demande, int articles);
}
