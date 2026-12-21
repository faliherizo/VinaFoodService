package ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.CoutsServiceLecture;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.CoutServiceVue;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.CoutService;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.port.CoutsServiceRepository;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.DemandeId;
import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.depot.CoutServiceDepot;
import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.mappeur.ImputationPersistanceMappeur;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/** Coût de revient d'un service servi (ADR 0176), consigné une seule fois : sa clé est celle de la demande. */
@Repository
public class CoutsServiceAdaptateur implements CoutsServiceRepository, CoutsServiceLecture {

    private final CoutServiceDepot depot;
    private final PorteeLocataire portee;

    public CoutsServiceAdaptateur(CoutServiceDepot depot, PorteeLocataire portee) {
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @Transactional
    public boolean consigner(CoutService cout) {
        portee.appliquer(cout.identite().locataire());
        return depot.consigner(ImputationPersistanceMappeur.jpa(cout)) == 1;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CoutServiceVue> du(LocataireId locataire, DemandeId demande) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndId(locataire.valeur(), demande.valeur()).map(ImputationPersistanceMappeur::vue);
    }
}
