package ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.PorteeTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.LireParametresTarificationRequete;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ParametresTarificationVue;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.ParametresTarification;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.port.ParametresTarificationRepository;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PermissionTarification;

/** Seuil de variation du tenant, ou celui par défaut à la version 0 (VF-03, CA-8), comme les paramètres de prévision (VF-16). */
public class LireParametresTarificationGestionnaire {

    private final ParametresTarificationRepository parametres;
    private final PorteeTarification portee;

    public LireParametresTarificationGestionnaire(ParametresTarificationRepository parametres, PorteeTarification portee) {
        this.parametres = parametres;
        this.portee = portee;
    }

    @ReferentielBorne
    public ParametresTarificationVue traiter(LireParametresTarificationRequete requete) {
        portee.perimetre(PermissionTarification.LIRE);
        ParametresTarification lus = parametres.charger(requete.locataire())
                .orElseGet(() -> ParametresTarification.parDefaut(requete.locataire()));
        return new ParametresTarificationVue(lus.seuil().pourcentage(), lus.revision().version().numero());
    }
}
