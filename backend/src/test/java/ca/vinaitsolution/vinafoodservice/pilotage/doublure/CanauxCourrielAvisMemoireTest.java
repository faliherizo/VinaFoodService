package ca.vinaitsolution.vinafoodservice.pilotage.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.CanauxCourrielAvisRepository;

import java.util.UUID;

class CanauxCourrielAvisMemoireTest implements CanauxCourrielAvisContrat {

    private final CanauxCourrielAvisMemoire memoire = new CanauxCourrielAvisMemoire();
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final LocataireId autre = new LocataireId(UUID.randomUUID());

    @Override
    public CanauxCourrielAvisRepository canaux() {
        return memoire;
    }

    @Override
    public LocataireId locataire() {
        return locataire;
    }

    @Override
    public LocataireId autreLocataire() {
        return autre;
    }
}
