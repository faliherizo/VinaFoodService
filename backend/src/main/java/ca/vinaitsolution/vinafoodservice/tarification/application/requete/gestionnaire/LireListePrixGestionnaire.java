package ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.tarification.application.port.ListePrixLecture;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.PorteeTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.LireListePrixRequete;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ListePrixVue;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PermissionTarification;

import java.util.Optional;

/** En-tête d'une liste de prix et sa version (VF-03, CA-12) ; vide si elle est inconnue ou d'un autre tenant. */
public class LireListePrixGestionnaire {

    private final ListePrixLecture lecture;
    private final PorteeTarification portee;

    public LireListePrixGestionnaire(ListePrixLecture lecture, PorteeTarification portee) {
        this.lecture = lecture;
        this.portee = portee;
    }

    public Optional<ListePrixVue> traiter(LireListePrixRequete requete) {
        portee.exiger(PermissionTarification.LIRE);
        return lecture.liste(requete.locataire(), requete.liste());
    }
}
