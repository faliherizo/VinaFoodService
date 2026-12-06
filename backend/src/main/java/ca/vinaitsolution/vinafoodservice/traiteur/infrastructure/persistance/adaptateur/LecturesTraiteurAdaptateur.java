package ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.traiteur.application.critere.CriteresDemandes;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.DemandesLecture;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.ParametresTraiteurLecture;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.DemandeDetailVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.DemandeResumeVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.ParametresTraiteurVue;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.DemandeId;
import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.depot.ParametresTraiteurDepot;
import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.mappeur.TraiteurPersistanceMappeur;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;
import java.util.Optional;

/** Projections du service de traiteur (CQRS, ADR 0003) : lues directement en vues, sans charger d'agrégat. */
public class LecturesTraiteurAdaptateur implements DemandesLecture, ParametresTraiteurLecture {

    private final DemandeTraiteurRepositoryAdaptateur.Depots depots;
    private final ParametresTraiteurDepot parametres;
    private final PorteeLocataire portee;

    public LecturesTraiteurAdaptateur(DemandeTraiteurRepositoryAdaptateur.Depots depots, ParametresTraiteurDepot parametres,
                                      PorteeLocataire portee) {
        this.depots = Objects.requireNonNull(depots, "depots");
        this.parametres = parametres;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<DemandeResumeVue> duDemandeur(LocataireId locataire, Acteur demandeur, Pagination pagination) {
        portee.appliquer(locataire);
        org.springframework.data.domain.Page<DemandeResumeVue> lues = depots.demandes().duDemandeur(locataire.valeur(),
                demandeur.sujet(), demande(pagination)).map(TraiteurPersistanceMappeur::resume);
        return new Page<>(lues.getContent(), pagination.page(), pagination.taille(), lues.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public Page<DemandeResumeVue> duSite(LocataireId locataire, CriteresDemandes criteres, Pagination pagination) {
        portee.appliquer(locataire);
        org.springframework.data.domain.Page<DemandeResumeVue> lues = depots.demandes().duSite(locataire.valeur(),
                criteres.site().valeur(), criteres.etats().stream().map(Enum::name).toList(), demande(pagination))
                .map(TraiteurPersistanceMappeur::resume);
        return new Page<>(lues.getContent(), pagination.page(), pagination.taille(), lues.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<DemandeDetailVue> detail(LocataireId locataire, DemandeId demande) {
        portee.appliquer(locataire);
        return depots.demandes().findByLocataireIdAndId(locataire.valeur(), demande.valeur()).map(ligne -> TraiteurPersistanceMappeur
                .detail(ligne, depots.etapes().findFirst50ByLocataireIdAndDemandeIdOrderByRangAsc(locataire.valeur(), demande.valeur()),
                        depots.articles().findFirst30ByLocataireIdAndDemandeIdOrderByRangAsc(locataire.valeur(), demande.valeur())));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ParametresTraiteurVue> parametres(LocataireId locataire) {
        portee.appliquer(locataire);
        return parametres.findByLocataireId(locataire.valeur()).map(TraiteurPersistanceMappeur::vue);
    }

    private static PageRequest demande(Pagination pagination) {
        return PageRequest.of(pagination.page() - 1, pagination.taille());
    }
}
