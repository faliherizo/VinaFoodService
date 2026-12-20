package ca.vinaitsolution.vinafoodservice.traiteur.doublure;

import ca.vinaitsolution.vinafoodservice.traiteur.application.port.CoutsServiceLecture;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.ImputationTraiteurLecture;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.port.CoutsServiceRepository;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.port.DemandeTraiteurRepository;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.port.ImputationTraiteurRepository;

class ImputationTraiteurMemoireTest implements ImputationTraiteurContrat {

    private final ImputationTraiteurMemoire memoire = new ImputationTraiteurMemoire();
    private final DemandesTraiteurMemoire demandes = new DemandesTraiteurMemoire();

    @Override
    public ImputationTraiteurRepository imputations() {
        return memoire;
    }

    @Override
    public ImputationTraiteurLecture lecture() {
        return memoire;
    }

    @Override
    public CoutsServiceRepository couts() {
        return memoire;
    }

    @Override
    public CoutsServiceLecture lectureCouts() {
        return memoire;
    }

    @Override
    public DemandeTraiteurRepository demandes() {
        return demandes;
    }
}
