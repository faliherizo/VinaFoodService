package ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.integration.adaptateur;

import ca.vinaitsolution.vinafoodservice.catalogue.application.port.RepertoireDenrees;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.port.DenreesComptables;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.DenreeDesigneeVue;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Denrées que le connecteur financier peut désigner (VF-41) : le catalogue sert le port de l'intégration, comme pour la reprise
 * (le catalogue dépend déjà de l'intégration ; l'inverse formerait un cycle). Retirées comprises.
 */
@Component
public class DenreesComptablesAdaptateur implements DenreesComptables {

    private final RepertoireDenrees denrees;

    public DenreesComptablesAdaptateur(RepertoireDenrees denrees) {
        this.denrees = denrees;
    }

    @Override
    public boolean existe(LocataireId locataire, DenreeDesigneeVue denree) {
        return !denrees.denrees(locataire, Set.of(denree.id())).isEmpty();
    }
}
