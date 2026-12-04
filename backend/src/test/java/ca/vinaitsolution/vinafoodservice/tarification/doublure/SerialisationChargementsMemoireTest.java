package ca.vinaitsolution.vinafoodservice.tarification.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.SerialisationChargements;

import java.time.Duration;

class SerialisationChargementsMemoireTest implements SerialisationChargementsContrat {

    @Override
    public SerialisationChargements serialisation(Duration attente) {
        return new SerialisationChargementsMemoire(attente);
    }

    @Override
    public LocataireId locataire() {
        return TarificationFabrique.locataire();
    }
}
