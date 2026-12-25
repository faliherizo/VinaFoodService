package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.catalogue.adaptateur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.DenreesSubstituables;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ConversionsDenree;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.catalogue.application.port.RepertoireDenrees;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.DenreeRepertorieeVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Denrées substituables vues de l'approvisionnement (VF-91) : les denrées actives que le catalogue trouve pour un texte, par nom, avec
 * leur unité principale ; au plus {@value DenreesSubstituables#PROPOSITIONS_MAX}.
 */
@Component
public class DenreesSubstituablesAdaptateur implements DenreesSubstituables {

    private final RepertoireDenrees repertoire;

    public DenreesSubstituablesAdaptateur(RepertoireDenrees repertoire) {
        this.repertoire = repertoire;
    }

    @Override
    public Map<DenreeId, ConversionsDenree> rechercher(LocataireId locataire, String texte) {
        Map<DenreeId, ConversionsDenree> trouvees = new LinkedHashMap<>();
        repertoire.rechercher(locataire, texte).stream().filter(DenreeRepertorieeVue::estActive).limit(PROPOSITIONS_MAX)
                .forEach(denree -> trouvees.put(new DenreeId(denree.id()),
                        new ConversionsDenree(denree.nom(), new UniteId(denree.unitePrincipaleId()), Map.of())));
        return trouvees;
    }
}
