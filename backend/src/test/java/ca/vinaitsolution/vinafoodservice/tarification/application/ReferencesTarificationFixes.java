package ca.vinaitsolution.vinafoodservice.tarification.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.ReferencesTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ReferenceVue;

import java.util.List;
import java.util.UUID;

/** Fournisseurs et sites d'essai, identiques pour tout tenant ; les autres organisations du tenant n'en font pas partie. */
final class ReferencesTarificationFixes implements ReferencesTarification {

    static final ReferenceVue DISTRIBUTION_NORD = new ReferenceVue(UUID.randomUUID(), "DIST-NORD", "Distribution Nord");
    static final ReferenceVue CAMP = new ReferenceVue(UUID.randomUUID(), "CAMP", "Camp du lac");
    static final ReferenceVue CHANTIER = new ReferenceVue(UUID.randomUUID(), "CHANTIER", "Chantier sud");

    @Override
    public List<ReferenceVue> fournisseurs(LocataireId locataire) {
        return List.of(DISTRIBUTION_NORD);
    }

    @Override
    public List<ReferenceVue> sites(LocataireId locataire) {
        return List.of(CAMP, CHANTIER);
    }
}
