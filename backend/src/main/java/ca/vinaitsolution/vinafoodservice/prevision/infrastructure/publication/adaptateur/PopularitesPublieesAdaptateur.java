package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.PopularitesPubliees;
import ca.vinaitsolution.vinafoodservice.prevision.application.service.DonneesPopularite;
import ca.vinaitsolution.vinafoodservice.prevision.application.service.EstimationsPopularite;
import ca.vinaitsolution.vinafoodservice.prevision.application.service.PublicationPopularite;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PopulariteVue;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.ParametresPopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.politique.PolitiquePopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ChoixOfferts;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypeRepasId;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Implémente le port publié : les services observés du site sont chargés une fois pour tous les repas demandés, puis chacun est
 * estimé par la stratégie du tenant (ADR 0104, 0126), comme l'écran de la popularité.
 */
@Component
public class PopularitesPublieesAdaptateur implements PopularitesPubliees {

    private final EstimationsPopularite estimations;

    public PopularitesPublieesAdaptateur(EstimationsPopularite estimations) {
        this.estimations = estimations;
    }

    @Override
    public List<PopulariteVue> popularites(LocataireId locataire, Demande demande) {
        if (demande.repas().isEmpty()) {
            return List.of();
        }
        ParametresPopularite parametres = estimations.parametres(locataire);
        PolitiquePopularite strategie = estimations.strategie(parametres);
        DonneesPopularite donnees = DonneesPopularite.charger(estimations.sources(), new DonneesPopularite.Cible(locataire,
                new SiteId(demande.site()), parametres.reglage(), demande.repas().stream().map(repas -> new TypeRepasId(repas.typeRepas()))
                .collect(Collectors.toSet())), demande.repas().stream().map(Repas::jour).toList(), estimations.horloge().aujourdhui());
        return demande.repas().stream().map(repas -> {
            ChoixOfferts configuration = ChoixOfferts.de(repas.typesPlat().stream().map(TypePlatId::new)
                    .collect(Collectors.toSet()));
            TypeRepasId typeRepas = new TypeRepasId(repas.typeRepas());
            return PublicationPopularite.vue(repas.jour(), typeRepas, configuration,
                    donnees.estimer(strategie, repas.jour(), typeRepas, configuration));
        }).toList();
    }
}
