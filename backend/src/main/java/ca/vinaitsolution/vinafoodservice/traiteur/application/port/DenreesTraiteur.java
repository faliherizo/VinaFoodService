package ca.vinaitsolution.vinafoodservice.traiteur.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.DenreeTraiteurVue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Denrées du catalogue vues du service de traiteur (couche anticorruption vers catalogue) : nom, état, unité principale. */
public interface DenreesTraiteur {

    /** Denrées actives dont le nom ou le code contient le texte, par nom ; au plus 20. */
    @ReferentielBorne
    List<DenreeTraiteurVue> rechercher(LocataireId locataire, String texte);

    /** Denrées demandées (au plus 30), actives ou retirées ; une denrée inconnue ou d'un autre tenant est absente. */
    Map<UUID, DenreeTraiteurVue> parIdentifiants(LocataireId locataire, Set<UUID> denrees);
}
