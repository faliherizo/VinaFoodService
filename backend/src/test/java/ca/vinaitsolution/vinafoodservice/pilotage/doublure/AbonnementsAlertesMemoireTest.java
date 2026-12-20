package ca.vinaitsolution.vinafoodservice.pilotage.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.AbonnementsAlertesRepository;

import java.util.UUID;

class AbonnementsAlertesMemoireTest implements AbonnementsAlertesContrat {

    private final AbonnementsAlertesMemoire memoire = new AbonnementsAlertesMemoire();
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final LocataireId autre = new LocataireId(UUID.randomUUID());

    @Override
    public AbonnementsAlertesRepository abonnements() {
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
