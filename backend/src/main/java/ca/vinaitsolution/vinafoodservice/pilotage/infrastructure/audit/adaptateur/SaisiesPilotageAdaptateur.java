package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.audit.adaptateur;

import ca.vinaitsolution.vinafoodservice.audit.application.port.SaisiesPubliees;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresSaisiesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.mappeur.ParSiteMappeur;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.SaisiesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.SaisiePilotageVue;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Saisies tracées de plusieurs sites, lues en une fois par le port publié du journal des saisies (VF-31, VF-34b, EF-62). */
@Component
public class SaisiesPilotageAdaptateur implements SaisiesPilotage {

    private final SaisiesPubliees saisies;

    public SaisiesPilotageAdaptateur(SaisiesPubliees saisies) {
        this.saisies = saisies;
    }

    @Override
    @LectureComposeeBornee(borne = "≤ 200 sites ; par site, ≤ 5 000 saisies")
    public Map<UUID, List<SaisiePilotageVue>> saisies(LocataireId locataire, CriteresSaisiesPilotage criteres) {
        return ParSiteMappeur.traduire(saisies.saisies(locataire, new SaisiesPubliees.Fenetre(ParSiteMappeur.textes(criteres.sites()),
                criteres.depuis(), criteres.jusqua())), saisie -> new SaisiePilotageVue(saisie.nature(), saisie.objet(), saisie.jour(),
                saisie.valeur(), saisie.auteur(), saisie.le()));
    }
}
