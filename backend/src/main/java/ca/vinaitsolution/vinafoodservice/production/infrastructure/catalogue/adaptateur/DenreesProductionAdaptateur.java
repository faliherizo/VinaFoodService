package ca.vinaitsolution.vinafoodservice.production.infrastructure.catalogue.adaptateur;

import ca.vinaitsolution.vinafoodservice.catalogue.application.port.RepertoireDenrees;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.DenreeRepertorieeVue;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.production.application.port.DenreesProduction;
import ca.vinaitsolution.vinafoodservice.production.application.vue.DenreeProductionVue;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.DenreeId;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Couche anticorruption vers le port publié du catalogue {@link RepertoireDenrees} : nom, état et unité principale. */
@Component
public class DenreesProductionAdaptateur implements DenreesProduction {

    private final RepertoireDenrees denrees;

    public DenreesProductionAdaptateur(RepertoireDenrees denrees) {
        this.denrees = denrees;
    }

    @Override
    @ReferentielBorne
    public List<DenreeProductionVue> rechercher(LocataireId locataire, String texte) {
        return denrees.rechercher(locataire, texte).stream().map(DenreesProductionAdaptateur::denree).toList();
    }

    @Override
    public Optional<DenreeProductionVue> denree(LocataireId locataire, DenreeId denree) {
        return denrees.denrees(locataire, Set.of(denree.valeur())).stream().findFirst().map(DenreesProductionAdaptateur::denree);
    }

    private static DenreeProductionVue denree(DenreeRepertorieeVue vue) {
        return new DenreeProductionVue(vue.id(), vue.nom(), vue.estActive(), vue.unitePrincipaleId());
    }
}
