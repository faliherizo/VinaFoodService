package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.production.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresJoursSites;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.BilansMetsPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.BilanMetsPilotageVue;
import ca.vinaitsolution.vinafoodservice.production.application.port.BilansMetsPublies;
import ca.vinaitsolution.vinafoodservice.production.application.vue.BilanMetsPublieVue;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Bilans des mets produits de plusieurs sites, lus en une fois par le port publié de la production (VF-39). */
@Component
public class BilansMetsPilotageAdaptateur implements BilansMetsPilotage {

    private final BilansMetsPublies bilans;

    public BilansMetsPilotageAdaptateur(BilansMetsPublies bilans) {
        this.bilans = bilans;
    }

    @Override
    @LectureComposeeBornee(borne = "≤ 200 sites, ≤ 31 jours ; ≤ 200 000 bilans de mets")
    public Map<UUID, List<BilanMetsPilotageVue>> bilans(LocataireId locataire, CriteresJoursSites criteres) {
        Map<UUID, List<BilanMetsPilotageVue>> parSite = new LinkedHashMap<>();
        bilans.bilans(locataire, new BilansMetsPublies.Demande(criteres.sites(), criteres.du(), criteres.au()))
                .forEach((site, lus) -> parSite.put(site, lus.stream().map(BilansMetsPilotageAdaptateur::bilan).toList()));
        return parSite;
    }

    static BilanMetsPilotageVue bilan(BilanMetsPublieVue lu) {
        BilanMetsPublieVue.Portions portions = lu.portions();
        return new BilanMetsPilotageVue(lu.jour(), lu.typeRepasId(), new BilanMetsPilotageVue.Mets(lu.recetteId(), lu.nomMets()),
                portions.produites(), new BilanMetsPilotageVue.Sorties(portions.servies(), portions.surplus(), portions.perdues()));
    }
}
