package ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.locataire.application.port.FournisseurIdentiteLecture;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.LireFournisseurIdentiteRequete;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.ReglageFournisseurVue;

import java.util.Optional;

/** Fournisseur d'un tenant ; vide s'il n'en a pas encore. */
public class LireFournisseurIdentiteGestionnaire {

    private final FournisseurIdentiteLecture lecture;

    public LireFournisseurIdentiteGestionnaire(FournisseurIdentiteLecture lecture) {
        this.lecture = lecture;
    }

    public Optional<ReglageFournisseurVue> traiter(LireFournisseurIdentiteRequete requete) {
        return lecture.duLocataire(requete.locataire());
    }
}
