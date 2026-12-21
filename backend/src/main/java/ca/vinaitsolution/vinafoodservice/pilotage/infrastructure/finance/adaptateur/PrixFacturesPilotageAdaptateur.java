package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.finance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.port.PrixFacturesPublies;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.PrixFactureePublieVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresJoursSites;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.PrixFacturesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.PrixFacturePilotageVue;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Lignes de factures de plusieurs sites, rapprochées et lues en une fois par le port publié de la finance (VF-60). */
@Component
public class PrixFacturesPilotageAdaptateur implements PrixFacturesPilotage {

    private final PrixFacturesPublies factures;

    public PrixFacturesPilotageAdaptateur(PrixFacturesPublies factures) {
        this.factures = factures;
    }

    @Override
    @LectureComposeeBornee(borne = "≤ 200 sites, ≤ 31 jours ; ≤ 1 500 factures")
    public Map<UUID, List<PrixFacturePilotageVue>> lignes(LocataireId locataire, CriteresJoursSites criteres) {
        Map<UUID, List<PrixFacturePilotageVue>> parSite = new LinkedHashMap<>();
        factures.lignes(locataire, new PrixFacturesPublies.Demande(criteres.sites(), criteres.du(), criteres.au()))
                .forEach((site, lues) -> parSite.put(site, lues.stream().map(PrixFacturesPilotageAdaptateur::ligne).toList()));
        return parSite;
    }

    static PrixFacturePilotageVue ligne(PrixFactureePublieVue lue) {
        PrixFactureePublieVue.Facture facture = lue.facture();
        return new PrixFacturePilotageVue(new PrixFacturePilotageVue.Facture(facture.id(), facture.numero(), facture.date(),
                facture.fournisseurNom(), facture.commandeNumero(), facture.livreeLe()), lue.denreeId(), lue.designation(), lue.quantite(),
                new PrixFacturePilotageVue.Prix(lue.prix().facture(), lue.prix().convenu(), lue.prix().toleranceAccord(), lue.prix().accord()));
    }
}
