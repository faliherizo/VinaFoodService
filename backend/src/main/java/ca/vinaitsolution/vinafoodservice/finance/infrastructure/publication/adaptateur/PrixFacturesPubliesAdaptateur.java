package ca.vinaitsolution.vinafoodservice.finance.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.port.PrixFacturesPublies;
import ca.vinaitsolution.vinafoodservice.finance.application.service.RapprochementPrixFactures;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.PrixFactureePublieVue;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Prix facturés publiés (VF-60), rapprochés comme la finance les rapproche elle-même, dans une transaction en lecture seule. */
@Component
public class PrixFacturesPubliesAdaptateur implements PrixFacturesPublies {

    private final RapprochementPrixFactures rapprochement;

    public PrixFacturesPubliesAdaptateur(RapprochementPrixFactures rapprochement) {
        this.rapprochement = rapprochement;
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "≤ 200 sites, ≤ 31 jours ; ≤ 1 500 factures, réceptions par lots de 300, prix une lecture par facture")
    public Map<UUID, List<PrixFactureePublieVue>> lignes(LocataireId locataire, Demande demande) {
        return rapprochement.lignes(locataire, demande);
    }
}
