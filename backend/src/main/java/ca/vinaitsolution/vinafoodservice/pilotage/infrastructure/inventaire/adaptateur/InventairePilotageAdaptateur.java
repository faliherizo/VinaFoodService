package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.inventaire.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.InventairesPublies;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.InventairePilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.EtatInventairePilotageVue;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/** État de l'inventaire des sites, publié par l'inventaire (VF-11). */
@Component
public class InventairePilotageAdaptateur implements InventairePilotage {

    private final InventairesPublies inventaires;

    public InventairePilotageAdaptateur(InventairesPublies inventaires) {
        this.inventaires = inventaires;
    }

    @Override
    @LectureComposeeBornee(borne = "≤ 200 sites ; par site, ≤ 6 000 positions et derniers comptes")
    public List<EtatInventairePilotageVue> etats(LocataireId locataire, Set<UUID> sites) {
        return inventaires.etats(locataire, sites).stream().map(etat -> new EtatInventairePilotageVue(etat.siteId(), etat.valeur(),
                etat.nombreDenrees(), new EtatInventairePilotageVue.Surveillance(etat.nombreNegatifs(), etat.nombreHorsSeuil()))).toList();
    }
}
