package ca.vinaitsolution.vinafoodservice.pilotage.api.mappeur;

import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.FacteurIndicateurReponse;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.IndicateurTableauReponse;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.PeriodeReponse;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.SitePilotageReponse;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.TableauDeBordPilotageReponse;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.ValeurSiteIndicateurReponse;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.IndicateurTableauVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.SitePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.TableauDeBordPilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.MesureIndicateur;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Periode;

import java.util.List;
import java.util.Optional;

/** Conversion du tableau de bord vers l'API : énumérations par leur nom, valeurs absentes à {@code null}, sites dans leur ordre. */
public final class TableauDeBordMappeur {

    private TableauDeBordMappeur() {
    }

    public static TableauDeBordPilotageReponse reponse(TableauDeBordPilotageVue vue) {
        return new TableauDeBordPilotageReponse(vue.profil().map(Enum::name).orElse(null), vue.profils().stream().map(Enum::name).toList(),
                periode(vue.cadrage().periode()), vue.cadrage().periodeComparee().map(TableauDeBordMappeur::periode).orElse(null),
                vue.cadrage().site().orElse(null), vue.sites().stream().map(site -> new SitePilotageReponse(site.id(), site.nom()))
                .toList(), vue.indicateurs().stream().map(indicateur -> indicateur(indicateur, vue.sites())).toList(),
                vue.composition().orElse(null));
    }

    private static IndicateurTableauReponse indicateur(IndicateurTableauVue vue, List<SitePilotageVue> sites) {
        Optional<MesureIndicateur> mesure = vue.mesure();
        return new IndicateurTableauReponse(vue.indicateur().name(), vue.indicateur().unite().name(), vue.indicateur().horizon().name(),
                vue.etat().name(), vue.motif().orElse(null), periode(vue.bornes().periode()),
                vue.bornes().periodeComparee().map(TableauDeBordMappeur::periode).orElse(null), vue.bornes().nombreSites(),
                mesure.flatMap(valeurs -> valeurs.valeurs().valeur()).orElse(null),
                mesure.flatMap(valeurs -> valeurs.valeurs().comparee()).orElse(null),
                mesure.map(valeurs -> valeurs.valeurs().estPartiel()).orElse(false),
                mesure.map(MesureIndicateur::facteurs).orElse(List.of()).stream()
                        .map(facteur -> new FacteurIndicateurReponse(facteur.code(), facteur.valeur())).toList(),
                mesure.map(valeurs -> parSite(valeurs, sites)).orElse(List.of()), mesure.flatMap(MesureIndicateur::devise).orElse(null));
    }

    private static List<ValeurSiteIndicateurReponse> parSite(MesureIndicateur mesure, List<SitePilotageVue> sites) {
        return sites.stream().filter(site -> mesure.parSite().containsKey(site.id()))
                .map(site -> new ValeurSiteIndicateurReponse(site.id(), site.nom(), mesure.parSite().get(site.id()))).toList();
    }

    private static PeriodeReponse periode(Periode periode) {
        return new PeriodeReponse(periode.debut(), periode.fin());
    }
}
