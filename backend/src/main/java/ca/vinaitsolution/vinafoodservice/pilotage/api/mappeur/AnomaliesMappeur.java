package ca.vinaitsolution.vinafoodservice.pilotage.api.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.AnomaliesReponse;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.ParametresAnomaliesDemande;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.ParametresAnomaliesReponse;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.SitePilotageReponse;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.RemplacerParametresAnomaliesCommande;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AnomalieVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AnomaliesPilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.ParametresAnomaliesVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Anomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.BornesSeuil;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.ReglageAnomalie;

import java.util.List;
import java.util.Optional;

/** Traduction des anomalies et de leurs paramètres vers l'API, et des paramètres saisis vers la commande. */
public final class AnomaliesMappeur {

    private AnomaliesMappeur() {
    }

    public static AnomaliesReponse reponse(AnomaliesPilotageVue vue) {
        return new AnomaliesReponse(new PageReponse<>(vue.page().elements().stream().map(AnomaliesMappeur::anomalie).toList(),
                vue.page().page(), vue.page().taille(), vue.page().total(), vue.page().totalPages()), vue.depuis(), vue.aExaminer(),
                vue.sites().stream().map(site -> new SitePilotageReponse(site.id(), site.nom())).toList(),
                vue.indisponibles().stream().sorted().toList());
    }

    private static AnomaliesReponse.AnomalieReponse anomalie(AnomalieVue vue) {
        Anomalie anomalie = vue.anomalie();
        Anomalie.Objet objet = anomalie.objet();
        return new AnomaliesReponse.AnomalieReponse(anomalie.cle(), anomalie.type().name(), anomalie.gravite().name(), vue.etat().name(),
                new AnomaliesReponse.SiteAnomalieReponse(anomalie.siteId(), vue.nomSite()),
                new AnomaliesReponse.ObjetAnomalieReponse(objet.nature().name(), objet.cle(), objet.nom()), anomalie.jour(),
                anomalie.facteurs().stream().map(facteur -> new AnomaliesReponse.FacteurAnomalieReponse(facteur.code(), facteur.valeur()))
                        .toList(),
                anomalie.faussees().stream().map(Enum::name).sorted().toList(),
                new AnomaliesReponse.LienAnomalieReponse(objet.nature().ecran().name(), anomalie.siteId(), anomalie.jour()));
    }

    public static ParametresAnomaliesReponse parametres(ParametresAnomaliesVue vue) {
        return new ParametresAnomaliesReponse(vue.reglages().stream().map(AnomaliesMappeur::reglage).toList(), vue.version());
    }

    private static ParametresAnomaliesReponse.ReglageAnomalieReponse reglage(ReglageAnomalie reglage) {
        return new ParametresAnomaliesReponse.ReglageAnomalieReponse(reglage.type().name(), reglage.estActif(),
                borne(reglage.seuil(), reglage.type().seuil()), borne(reglage.fenetre(), reglage.type().fenetre()));
    }

    private static ParametresAnomaliesReponse.BorneAnomalieReponse borne(int valeur, BornesSeuil bornes) {
        return new ParametresAnomaliesReponse.BorneAnomalieReponse(valeur, bornes.unite().name(), bornes.minimum(), bornes.maximum(),
                bornes.parDefaut());
    }

    public static List<RemplacerParametresAnomaliesCommande.ReglageSaisi> saisie(ParametresAnomaliesDemande demande) {
        return Optional.ofNullable(demande.reglages()).orElse(List.of()).stream()
                .map(reglage -> new RemplacerParametresAnomaliesCommande.ReglageSaisi(Optional.ofNullable(reglage.type()),
                        Optional.ofNullable(reglage.actif()), Optional.ofNullable(reglage.seuil()), Optional.ofNullable(reglage.fenetre())))
                .toList();
    }
}
