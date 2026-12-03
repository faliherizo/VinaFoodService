package ca.vinaitsolution.vinafoodservice.locataire.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.FournisseurIdentiteRepository;

class FournisseurIdentiteMemoireTest implements FournisseurIdentiteContrat {

    private final FournisseurIdentiteMemoire memoire = new FournisseurIdentiteMemoire();

    @Override
    public FournisseurIdentiteRepository fournisseurs() {
        return memoire;
    }

    @Override
    public LocataireId tenant() {
        return memoire.inscrire();
    }
}
