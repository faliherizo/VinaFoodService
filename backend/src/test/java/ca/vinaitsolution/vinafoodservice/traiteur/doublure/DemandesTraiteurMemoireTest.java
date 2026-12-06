package ca.vinaitsolution.vinafoodservice.traiteur.doublure;

import ca.vinaitsolution.vinafoodservice.traiteur.application.port.DemandesLecture;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.ParametresTraiteurLecture;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.port.DemandeTraiteurRepository;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.port.ParametresTraiteurRepository;

class DemandesTraiteurMemoireTest implements DemandesTraiteurContrat {

    private final DemandesTraiteurMemoire memoire = new DemandesTraiteurMemoire();

    @Override
    public DemandeTraiteurRepository demandes() {
        return memoire;
    }

    @Override
    public ParametresTraiteurRepository parametres() {
        return memoire;
    }

    @Override
    public DemandesLecture lecture() {
        return memoire;
    }

    @Override
    public ParametresTraiteurLecture lectureParametres() {
        return memoire;
    }
}
