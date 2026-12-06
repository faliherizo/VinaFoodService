package ca.vinaitsolution.vinafoodservice.organisation.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.PartenaireLecture;
import ca.vinaitsolution.vinafoodservice.organisation.application.requete.ListerPartenairesRequete;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.PartenaireVue;

import java.util.List;

/**
 * Organisations partenaires du tenant, triées par code (VF-01b, CA-1). Un utilisateur rattaché à un fournisseur ne voit que le sien :
 * la liste des concurrents et des prestataires du donneur d'ordre ne le regarde pas (ADR 0101, VF-35).
 */
public class ListerPartenairesGestionnaire {

    private final PartenaireLecture lecture;
    private final PorteeUtilisateur portee;

    public ListerPartenairesGestionnaire(PartenaireLecture lecture, PorteeUtilisateur portee) {
        this.lecture = lecture;
        this.portee = portee;
    }

    @ReferentielBorne
    public List<PartenaireVue> traiter(ListerPartenairesRequete requete) {
        List<PartenaireVue> partenaires = lecture.partenaires(requete.locataire());
        return portee.fournisseurRattache()
                .map(fournisseur -> partenaires.stream().filter(partenaire -> partenaire.id().toString().equals(fournisseur)).toList())
                .orElse(partenaires);
    }
}
