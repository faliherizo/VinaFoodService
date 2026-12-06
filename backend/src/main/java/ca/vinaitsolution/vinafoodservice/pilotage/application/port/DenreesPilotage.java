package ca.vinaitsolution.vinafoodservice.pilotage.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.DenreePilotageVue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Denrées du catalogue, retirées comprises (couche anticorruption) ; une denrée inconnue ou d'un autre tenant est absente. */
public interface DenreesPilotage {

    /** Au plus 6 000 denrées (borne du port publié du catalogue, refus au-delà). */
    @ReferentielBorne
    Map<UUID, DenreePilotageVue> denrees(LocataireId locataire, Set<UUID> denrees);

    /** Denrées actives dont le nom ou le code contient le texte, triées par nom ; au plus 20. */
    @ReferentielBorne
    List<DenreePilotageVue> rechercher(LocataireId locataire, String texte);
}
