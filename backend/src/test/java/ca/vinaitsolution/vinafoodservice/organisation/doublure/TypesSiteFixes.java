package ca.vinaitsolution.vinafoodservice.organisation.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.TypesSitePublies;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.TypeStructureVue;

import java.util.List;
import java.util.Map;

/** Doublure du port publié {@link TypesSitePublies} : types de site fixés par tenant ; aucun pour un tenant inconnu. */
public record TypesSiteFixes(Map<LocataireId, List<TypeStructureVue>> parTenant) implements TypesSitePublies {

    public TypesSiteFixes {
        parTenant = Map.copyOf(parTenant);
    }

    @Override
    public List<TypeStructureVue> typesSite(LocataireId locataire) {
        return parTenant.getOrDefault(locataire, List.of());
    }
}
