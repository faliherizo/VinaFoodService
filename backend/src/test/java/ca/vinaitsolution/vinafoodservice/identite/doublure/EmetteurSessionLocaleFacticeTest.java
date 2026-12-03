package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.identite.application.port.EmetteurSessionLocale;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;

import java.time.Duration;

class EmetteurSessionLocaleFacticeTest implements EmetteurSessionLocaleContrat {

    private final EmetteurSessionLocaleFactice emetteur = new EmetteurSessionLocaleFactice(new HorlogeReglable(MAINTENANT),
            Duration.ofHours(HEURES_MAXIMALES));

    @Override
    public EmetteurSessionLocale emetteur() {
        return emetteur;
    }
}
