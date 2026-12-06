package ca.vinaitsolution.vinafoodservice.pilotage.api.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.AlertesReponse;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.ParametresAlertesDemande;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.ParametresAlertesReponse;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.SitePilotageReponse;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.RemplacerParametresAlertesCommande;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AlerteVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AlertesPilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.DenreePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.ParametresAlertesVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Alerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.BornesSeuil;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.ReglageAlerte;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Traduction des alertes et de leurs paramètres vers l'API, et des paramètres saisis vers la commande. */
public final class AlertesMappeur {

    private AlertesMappeur() {
    }

    public static Pagination pagination(Integer page, Integer taille) {
        return new Pagination(Objects.requireNonNullElse(page, 1), Objects.requireNonNullElse(taille, Pagination.TAILLE_PAR_DEFAUT));
    }

    public static AlertesReponse reponse(AlertesPilotageVue vue) {
        return new AlertesReponse(new PageReponse<>(vue.page().elements().stream().map(AlertesMappeur::alerte).toList(),
                vue.page().page(), vue.page().taille(), vue.page().total(), vue.page().totalPages()),
                vue.sites().stream().map(site -> new SitePilotageReponse(site.id(), site.nom())).toList(),
                vue.indisponibles().stream().sorted().toList());
    }

    private static AlertesReponse.AlerteReponse alerte(AlerteVue vue) {
        Alerte alerte = vue.alerte();
        Alerte.Objet objet = alerte.objet();
        return new AlertesReponse.AlerteReponse(alerte.cle(), alerte.type().name(), alerte.gravite().name(), vue.etat().name(),
                new AlertesReponse.SiteAlerteReponse(alerte.siteId(), vue.nomSite()),
                new AlertesReponse.ObjetAlerteReponse(objet.nature().name(), objet.id(), objet.nom()), alerte.echeance().orElse(null),
                alerte.facteurs().stream().map(facteur -> new AlertesReponse.FacteurAlerteReponse(facteur.code(), facteur.valeur())).toList(),
                new AlertesReponse.LienAlerteReponse(objet.nature().ecran().name(), alerte.siteId(), objet.id()));
    }

    public static ParametresAlertesReponse parametres(ParametresAlertesVue vue) {
        return new ParametresAlertesReponse(vue.reglages().stream().map(AlertesMappeur::reglage).toList(),
                vue.niveaux().stream().map(niveau -> new ParametresAlertesReponse.NiveauCritiqueReponse(niveau.denreeId(),
                        niveau.denree().map(DenreePilotageVue::nom).orElse(null),
                        niveau.denree().map(DenreePilotageVue::unitePrincipaleId).orElse(null), niveau.siteId().orElse(null),
                        niveau.quantite())).toList(), vue.version());
    }

    private static ParametresAlertesReponse.ReglageAlerteReponse reglage(ReglageAlerte reglage) {
        BornesSeuil bornes = reglage.type().bornes();
        return new ParametresAlertesReponse.ReglageAlerteReponse(reglage.type().name(), reglage.estActif(), reglage.seuil(),
                bornes.unite().name(), bornes.minimum(), bornes.maximum(), bornes.parDefaut());
    }

    public static RemplacerParametresAlertesCommande.Saisie saisie(ParametresAlertesDemande demande) {
        return new RemplacerParametresAlertesCommande.Saisie(
                Optional.ofNullable(demande.reglages()).orElse(List.of()).stream().map(reglage -> new RemplacerParametresAlertesCommande
                        .ReglageSaisi(Optional.ofNullable(reglage.type()), Optional.ofNullable(reglage.actif()),
                        Optional.ofNullable(reglage.seuil()))).toList(),
                Optional.ofNullable(demande.niveaux()).orElse(List.of()).stream().map(niveau -> new RemplacerParametresAlertesCommande
                        .NiveauSaisi(Optional.ofNullable(niveau.denreeId()), Optional.ofNullable(niveau.siteId()),
                        Optional.ofNullable(niveau.quantite()))).toList());
    }
}
