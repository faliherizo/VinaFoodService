package ca.vinaitsolution.vinafoodservice.pilotage.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.PresencesConvivesPilotage;

import java.time.LocalDate;
import java.util.UUID;

class PresencesConvivesPilotageMemoireTest implements PresencesConvivesPilotageContrat {

    private final PresencesConvivesPilotageMemoire memoire = new PresencesConvivesPilotageMemoire();

    @Override
    public PresencesConvivesPilotage presences() {
        return memoire;
    }

    @Override
    public LocataireId tenant() {
        return new LocataireId(UUID.randomUUID());
    }

    @Override
    public void presenceReelle(LocataireId locataire, UUID site, LocalDate jour, int nombre) {
        memoire.presenceReelle(locataire, site, jour, nombre);
    }

    @Override
    public void cedule(LocataireId locataire, UUID site, int effectif, LocalDate premiereArrivee) {
        memoire.cedule(locataire, site, effectif, premiereArrivee);
    }
}
