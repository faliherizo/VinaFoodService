package ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.finance.application.port.TransfertLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.LireTransfertRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.TransfertDetailVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.TransfertVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionFinance;

import java.util.Optional;

/** Un transfert, lisible si son site émetteur ou son site bénéficiaire est dans la portée de lecture (ADR 0101) ; sinon vide (404). */
public class LireTransfertGestionnaire {

    private final TransfertLecture lecture;
    private final PorteeUtilisateur portee;

    public LireTransfertGestionnaire(TransfertLecture lecture, PorteeUtilisateur portee) {
        this.lecture = lecture;
        this.portee = portee;
    }

    public Optional<TransfertDetailVue> traiter(LireTransfertRequete requete) {
        return lecture.transfert(requete.locataire(), requete.transfert()).filter(detail -> lisible(detail.transfert()));
    }

    private boolean lisible(TransfertVue transfert) {
        String lire = PermissionFinance.LIRE.code();
        return portee.autorise(lire, transfert.description().siteEmetteurId().toString())
                || portee.autorise(lire, transfert.description().siteBeneficiaireId().toString());
    }
}
