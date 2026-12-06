package ca.vinaitsolution.vinafoodservice.production.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.production.application.port.LieuxProduction;
import ca.vinaitsolution.vinafoodservice.production.application.port.ReferencesProduction;
import ca.vinaitsolution.vinafoodservice.production.application.requete.ReferencesProductionRequete;
import ca.vinaitsolution.vinafoodservice.production.application.service.SiteLisible;
import ca.vinaitsolution.vinafoodservice.production.application.vue.ReferenceProductionVue;
import ca.vinaitsolution.vinafoodservice.production.application.vue.ReferencesProductionVue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Référentiels d'un site pour la production (ADR 0005) : valeurs des catalogues désignés par le tenant, retirées comprises, et les
 * lieux de stockage du site ; un rôle non désigné est nommé dans {@code cataloguesManquants}.
 */
public class ReferencesProductionGestionnaire {

    private final ReferencesProduction references;
    private final LieuxProduction lieux;
    private final SiteLisible site;

    public ReferencesProductionGestionnaire(ReferencesProduction references, LieuxProduction lieux, SiteLisible site) {
        this.references = references;
        this.lieux = lieux;
        this.site = site;
    }

    @LectureComposeeBornee(borne = "quatre référentiels bornés (≤ 200 valeurs chacun) et les lieux d'un site (≤ 200)")
    public ReferencesProductionVue traiter(ReferencesProductionRequete requete) {
        site.verifier(requete.locataire(), requete.site());
        List<String> manquants = new ArrayList<>();
        return new ReferencesProductionVue(valeurs(requete.locataire(), ReferencesProduction.ROLE_REPAS, manquants),
                valeurs(requete.locataire(), ReferencesProduction.ROLE_CATEGORIES, manquants),
                valeurs(requete.locataire(), ReferencesProduction.ROLE_CAUSES, manquants),
                references.valeurs(requete.locataire(), ReferencesProduction.ROLE_UNITES).orElseGet(List::of),
                lieux.lieux(requete.locataire(), requete.site()), manquants);
    }

    private List<ReferenceProductionVue> valeurs(LocataireId locataire, String role, List<String> manquants) {
        Optional<List<ReferenceProductionVue>> designees = references.valeurs(locataire, role);
        if (designees.isEmpty()) {
            manquants.add(role);
        }
        return designees.orElseGet(List::of);
    }
}
