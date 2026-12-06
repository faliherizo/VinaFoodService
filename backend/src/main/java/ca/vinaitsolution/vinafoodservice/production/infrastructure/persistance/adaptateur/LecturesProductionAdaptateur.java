package ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.production.application.critere.CriteresPertes;
import ca.vinaitsolution.vinafoodservice.production.application.port.JourneeLecture;
import ca.vinaitsolution.vinafoodservice.production.application.port.ParametresProductionLecture;
import ca.vinaitsolution.vinafoodservice.production.application.port.RegistresLecture;
import ca.vinaitsolution.vinafoodservice.production.application.vue.ParametresProductionVue;
import ca.vinaitsolution.vinafoodservice.production.application.vue.PerteVue;
import ca.vinaitsolution.vinafoodservice.production.application.vue.ProductionVue;
import ca.vinaitsolution.vinafoodservice.production.application.vue.SurplusVue;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.depot.ParametresProductionDepot;
import ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.depot.PerteDepot;
import ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.depot.ProductionDepot;
import ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.depot.SurplusDepot;
import ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.mappeur.ProductionPersistanceMappeur;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Projections du module production (CQRS, ADR 0003) : lues directement en vues, sans charger d'agrégat. */
public class LecturesProductionAdaptateur implements JourneeLecture, RegistresLecture, ParametresProductionLecture {

    private final Depots depots;
    private final PorteeLocataire portee;

    /** Dépôts lus. */
    public record Depots(ProductionDepot productions, SurplusDepot surplus, PerteDepot pertes, ParametresProductionDepot parametres) {

        public Depots {
            Objects.requireNonNull(productions, "productions");
            Objects.requireNonNull(surplus, "surplus");
            Objects.requireNonNull(pertes, "pertes");
            Objects.requireNonNull(parametres, "parametres");
        }
    }

    public LecturesProductionAdaptateur(Depots depots, PorteeLocataire portee) {
        this.depots = depots;
        this.portee = portee;
    }

    @Override
    @LectureComposeeBornee(borne = "un site, un jour : au plus 1 000 productions")
    @Transactional(readOnly = true)
    public List<ProductionVue> productions(LocataireId locataire, SiteId site, LocalDate jour) {
        portee.appliquer(locataire);
        return depots.productions().findFirst1000ByLocataireIdAndSiteIdAndJourOrderByTypeRepasIdAscNomMetsAscIdAsc(locataire.valeur(),
                site.valeur(), jour).stream().map(ProductionPersistanceMappeur::vue).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<SurplusVue> surplus(LocataireId locataire, SiteId site, LocalDate jour, Pagination pagination) {
        portee.appliquer(locataire);
        org.springframework.data.domain.Page<SurplusVue> lus = depots.surplus()
                .utilisables(locataire.valeur(), site.valeur(), jour, demande(pagination))
                .map(ProductionPersistanceMappeur::vue);
        return new Page<>(lus.getContent(), pagination.page(), pagination.taille(), lus.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PerteVue> pertes(LocataireId locataire, CriteresPertes criteres, Pagination pagination) {
        portee.appliquer(locataire);
        org.springframework.data.domain.Page<PerteVue> lues = depots.pertes().enVigueur(locataire.valeur(),
                new PerteDepot.Fenetre(criteres.site().valeur(), criteres.du(), criteres.au()), demande(pagination)).map(ProductionPersistanceMappeur::vue);
        return new Page<>(lues.getContent(), pagination.page(), pagination.taille(), lues.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ParametresProductionVue> parametres(LocataireId locataire) {
        portee.appliquer(locataire);
        return depots.parametres().findByLocataireId(locataire.valeur()).map(ProductionPersistanceMappeur::vue);
    }

    private static PageRequest demande(Pagination pagination) {
        return PageRequest.of(pagination.page() - 1, pagination.taille());
    }
}
