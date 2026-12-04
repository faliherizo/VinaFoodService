package ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.tarification.application.critere.CriteresListesPrix;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.ListePrixLecture;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.PorteeTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.ListerListesPrixRequete;
import ca.vinaitsolution.vinafoodservice.tarification.application.service.VisibiliteTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ListePrixVue;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PermissionTarification;

import java.util.List;

/** Listes de prix par page, les plus récentes en vigueur d'abord (VF-03, CA-12), dans le périmètre de l'utilisateur (VF-03b). */
public class ListerListesPrixGestionnaire {

    private final ListePrixLecture lecture;
    private final PorteeTarification portee;
    private final VisibiliteTarification visibilite;

    public ListerListesPrixGestionnaire(ListePrixLecture lecture, PorteeTarification portee, VisibiliteTarification visibilite) {
        this.lecture = lecture;
        this.portee = portee;
        this.visibilite = visibilite;
    }

    public Page<ListePrixVue> traiter(ListerListesPrixRequete requete) {
        CriteresListesPrix criteres = new CriteresListesPrix(requete.fournisseurId().map(FournisseurId::new), requete.quarantaine(),
                visibilite.fournisseurs(requete.locataire(), portee.perimetre(PermissionTarification.LIRE)));
        if (criteres.estVide()) {
            return new Page<>(List.of(), requete.pagination().page(), requete.pagination().taille(), 0);
        }
        return lecture.listes(requete.locataire(), criteres, requete.pagination());
    }
}
