package ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.finance.application.port.ControlePrixLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.LireDemandeRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.service.PorteeControle;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.DemandeDetailVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EtatAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PerimetreControle;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionControlePrix;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;

import java.util.Optional;

/** Une demande de la portée de lecture, en détail ; un brouillon n'existe pas pour le fournisseur (404). */
public class LireDemandeGestionnaire {

    private final ControlePrixLecture lecture;
    private final PorteeControle portee;

    public LireDemandeGestionnaire(ControlePrixLecture lecture, PorteeControle portee) {
        this.lecture = lecture;
        this.portee = portee;
    }

    public Optional<DemandeDetailVue> traiter(LireDemandeRequete requete) {
        PerimetreControle perimetre = portee.perimetre(PermissionControlePrix.LIRE);
        return lecture.demande(requete.locataire(), requete.demande())
                .filter(detail -> perimetre.couvre(new FournisseurId(detail.demande().destinataire().fournisseurId()),
                        new SiteId(detail.demande().destinataire().siteId())))
                .filter(detail -> perimetre.nature() != PerimetreControle.Nature.FOURNISSEUR
                        || detail.demande().etat() != EtatAjustement.BROUILLON);
    }
}
