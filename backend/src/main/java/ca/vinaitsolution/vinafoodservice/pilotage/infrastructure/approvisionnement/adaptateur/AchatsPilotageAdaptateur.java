package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.approvisionnement.adaptateur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.AchatsPublies;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.AchatPublieVue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.port.RepertoireDenrees;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.DenreeRepertorieeVue;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresFenetre;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.AchatsPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AchatPilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.RapportTropVaste;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Montants reçus lus par le port publié de l'approvisionnement, et famille d'aliments (catégorie) de chaque denrée lue par celui du
 * catalogue, en une lecture pour toutes les denrées (VF-51). Au-delà des denrées que le catalogue lit en une fois, le rapport est
 * refusé (422), jamais tronqué.
 */
@Component
public class AchatsPilotageAdaptateur implements AchatsPilotage {

    private final AchatsPublies achats;
    private final RepertoireDenrees denrees;

    public AchatsPilotageAdaptateur(AchatsPublies achats, RepertoireDenrees denrees) {
        this.achats = achats;
        this.denrees = denrees;
    }

    @Override
    @LectureComposeeBornee(borne = "≤ 200 sites ; ≤ 20 000 agrégats (site, fournisseur, denrée) ; familles de ≤ 6 000 denrées")
    public List<AchatPilotageVue> achats(LocataireId locataire, CriteresFenetre fenetre) {
        List<AchatPublieVue> lus = achats.achats(locataire, new AchatsPublies.Demande(fenetre.sites(), fenetre.periode().debut(),
                fenetre.periode().fin()));
        Set<UUID> identifiants = lus.stream().map(AchatPublieVue::denree).collect(Collectors.toSet());
        if (identifiants.size() > RepertoireDenrees.IDENTIFIANTS_MAX) {
            throw new RapportTropVaste();
        }
        Map<UUID, UUID> familles = identifiants.isEmpty() ? Map.of() : denrees.denrees(locataire, identifiants).stream()
                .collect(Collectors.toMap(DenreeRepertorieeVue::id, DenreeRepertorieeVue::categorieId));
        return lus.stream().map(achat -> new AchatPilotageVue(achat.site(), new AchatPilotageVue.Provenance(achat.fournisseur(),
                Optional.ofNullable(familles.get(achat.denree()))), new AchatPilotageVue.Denree(achat.denree(), achat.nomDenree()),
                achat.montant())).toList();
    }
}
