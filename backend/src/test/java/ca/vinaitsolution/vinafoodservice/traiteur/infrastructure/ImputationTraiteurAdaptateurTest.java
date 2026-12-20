package ca.vinaitsolution.vinafoodservice.traiteur.infrastructure;

import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.CoutsServiceLecture;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.ImputationTraiteurLecture;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.port.CoutsServiceRepository;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.port.DemandeTraiteurRepository;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.port.ImputationTraiteurRepository;
import ca.vinaitsolution.vinafoodservice.traiteur.doublure.ImputationTraiteurContrat;
import org.springframework.beans.factory.annotation.Autowired;

class ImputationTraiteurAdaptateurTest extends IntegrationPostgres implements ImputationTraiteurContrat {

    @Autowired
    private ImputationTraiteurRepository imputations;

    @Autowired
    private ImputationTraiteurLecture lecture;

    @Autowired
    private CoutsServiceRepository couts;

    @Autowired
    private CoutsServiceLecture lectureCouts;

    @Autowired
    private DemandeTraiteurRepository demandes;

    @Override
    public ImputationTraiteurRepository imputations() {
        return imputations;
    }

    @Override
    public ImputationTraiteurLecture lecture() {
        return lecture;
    }

    @Override
    public CoutsServiceRepository couts() {
        return couts;
    }

    @Override
    public CoutsServiceLecture lectureCouts() {
        return lectureCouts;
    }

    @Override
    public DemandeTraiteurRepository demandes() {
        return demandes;
    }
}
