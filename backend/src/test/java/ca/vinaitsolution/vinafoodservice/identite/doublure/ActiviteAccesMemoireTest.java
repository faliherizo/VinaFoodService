package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ActiviteAcces;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.EvenementAcces;

import java.time.Instant;
import java.util.Optional;

class ActiviteAccesMemoireTest implements ActiviteAccesContrat {

    private final ActiviteAccesMemoire memoire = new ActiviteAccesMemoire();

    @Override
    public ActiviteAcces activite() {
        return memoire;
    }

    @Override
    public void consigner(LocataireId locataire, EvenementAcces.Nature nature, Optional<String> sujet, Instant horodatage) {
        memoire.consigner(locataire, nature, sujet, horodatage);
    }
}
