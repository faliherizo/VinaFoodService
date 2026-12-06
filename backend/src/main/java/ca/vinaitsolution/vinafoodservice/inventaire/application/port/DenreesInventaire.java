package ca.vinaitsolution.vinafoodservice.inventaire.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.DenreeInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;

import java.util.Map;
import java.util.Set;

/** Denrées du catalogue, retirées comprises ; une denrée inconnue est absente (couche anticorruption). */
public interface DenreesInventaire {

    /** Au plus 6 000 denrées (borne du port publié du catalogue, refus au-delà). */
    Map<DenreeId, DenreeInventaireVue> denrees(LocataireId locataire, Set<DenreeId> denrees);
}
