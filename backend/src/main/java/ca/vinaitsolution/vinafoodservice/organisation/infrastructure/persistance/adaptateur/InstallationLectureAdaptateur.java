package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.InstallationLecture;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.InstallationVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.LieuStockageVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.RegionVue;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.depot.InstallationDepot;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.depot.LieuStockageDepot;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.depot.RegionDepot;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.mappeur.OrganisationPersistanceMappeur;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Projections de la structure du tenant, une requête par liste (aucune association JPA, donc aucun chargement par ligne). */
@Repository
public class InstallationLectureAdaptateur implements InstallationLecture {

    private static final Limit BORNE = Limit.of(ReferentielBorne.MAXIMUM);

    private final InstallationDepot installations;
    private final LieuStockageDepot lieux;
    private final RegionDepot regions;
    private final PorteeLocataire portee;

    public InstallationLectureAdaptateur(InstallationDepot installations, LieuStockageDepot lieux, RegionDepot regions, PorteeLocataire portee) {
        this.installations = installations;
        this.lieux = lieux;
        this.regions = regions;
        this.portee = portee;
    }

    @Override
    @ReferentielBorne
    @Transactional(readOnly = true)
    public List<InstallationVue> lister(LocataireId locataire, LocalDate aujourdhui) {
        portee.appliquer(locataire);
        return installations.findByLocataireIdOrderByDescriptionCode(locataire.valeur(), BORNE).stream()
                .map(site -> OrganisationPersistanceMappeur.vue(site, aujourdhui)).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<InstallationVue> parIdentifiant(LocataireId locataire, InstallationId id, LocalDate aujourdhui) {
        portee.appliquer(locataire);
        return installations.findByLocataireIdAndId(locataire.valeur(), id.valeur())
                .map(site -> OrganisationPersistanceMappeur.vue(site, aujourdhui));
    }

    @Override
    @ReferentielBorne
    @Transactional(readOnly = true)
    public List<LieuStockageVue> lieuxStockage(LocataireId locataire, InstallationId installation) {
        portee.appliquer(locataire);
        return lieux.findByLocataireIdAndInstallationIdOrderByDescriptionCode(locataire.valeur(), installation.valeur(), BORNE).stream()
                .map(OrganisationPersistanceMappeur::vue).toList();
    }

    @Override
    @ReferentielBorne
    @Transactional(readOnly = true)
    public List<RegionVue> regions(LocataireId locataire) {
        portee.appliquer(locataire);
        return regions.findByLocataireIdOrderByDescriptionCode(locataire.valeur(), BORNE).stream().map(OrganisationPersistanceMappeur::vue)
                .toList();
    }
}
