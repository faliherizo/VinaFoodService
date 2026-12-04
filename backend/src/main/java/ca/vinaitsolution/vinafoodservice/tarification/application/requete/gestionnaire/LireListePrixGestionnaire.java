package ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.tarification.application.port.ListePrixLecture;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.PorteeTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.LireListePrixRequete;
import ca.vinaitsolution.vinafoodservice.tarification.application.service.VisibiliteTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ListePrixVue;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PermissionTarification;

import java.util.Optional;

/** En-tête d'une liste de prix ; vide si elle est inconnue, d'un autre tenant ou hors du périmètre de l'utilisateur (ADR 0139). */
public class LireListePrixGestionnaire {

    private final ListePrixLecture lecture;
    private final PorteeTarification portee;
    private final VisibiliteTarification visibilite;

    public LireListePrixGestionnaire(ListePrixLecture lecture, PorteeTarification portee, VisibiliteTarification visibilite) {
        this.lecture = lecture;
        this.portee = portee;
        this.visibilite = visibilite;
    }

    public Optional<ListePrixVue> traiter(LireListePrixRequete requete) {
        return visibilite.liste(requete.locataire(), portee.perimetre(PermissionTarification.LIRE),
                lecture.liste(requete.locataire(), requete.liste()));
    }
}
