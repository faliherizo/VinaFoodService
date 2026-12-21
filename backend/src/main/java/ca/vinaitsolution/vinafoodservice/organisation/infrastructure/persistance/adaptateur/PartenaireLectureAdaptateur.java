package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.PartenaireLecture;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.AffectationVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.PartenaireVue;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PartenaireId;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.depot.AffectationSiteDepot;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.depot.PartenaireDepot;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.mappeur.PartenairePersistanceMappeur;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Projections des partenaires et de leurs affectations, sous la portée du tenant ; une requête par liste. */
@Repository
public class PartenaireLectureAdaptateur implements PartenaireLecture {

    private static final Limit BORNE = Limit.of(ReferentielBorne.MAXIMUM);

    private final PartenaireDepot partenaires;
    private final AffectationSiteDepot affectations;
    private final PorteeLocataire portee;

    public PartenaireLectureAdaptateur(PartenaireDepot partenaires, AffectationSiteDepot affectations, PorteeLocataire portee) {
        this.partenaires = partenaires;
        this.affectations = affectations;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public List<PartenaireVue> partenaires(LocataireId locataire) {
        portee.appliquer(locataire);
        return partenaires.findByLocataireIdOrderByDescriptionCode(locataire.valeur(), BORNE).stream().map(PartenairePersistanceMappeur::vue)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PartenaireVue> partenaire(LocataireId locataire, PartenaireId partenaire) {
        portee.appliquer(locataire);
        return partenaires.findByLocataireIdAndId(locataire.valeur(), partenaire.valeur()).map(PartenairePersistanceMappeur::vue);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AffectationVue> affectations(LocataireId locataire, PartenaireId partenaire, LocalDate aujourdhui) {
        portee.appliquer(locataire);
        return affectations.duPartenaire(locataire.valeur(), partenaire.valeur(), BORNE).stream()
                .map(affectation -> PartenairePersistanceMappeur.vue(affectation, aujourdhui)).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Set<UUID> sitesDesservis(LocataireId locataire, PartenaireId partenaire, LocalDate aujourdhui) {
        portee.appliquer(locataire);
        return Set.copyOf(affectations.sitesDesservis(locataire.valeur(), partenaire.valeur(), aujourdhui, BORNE));
    }
}
