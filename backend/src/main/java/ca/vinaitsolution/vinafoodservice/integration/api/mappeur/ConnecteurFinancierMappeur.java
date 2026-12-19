package ca.vinaitsolution.vinafoodservice.integration.api.mappeur;

import ca.vinaitsolution.vinafoodservice.integration.api.dto.ChargementComptableReponse;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.ConnecteurFinancierDemande;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.ConnecteurFinancierReponse;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.CorrespondanceComptableReponse;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.EnvoiComptableReponse;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.LigneRejeteeComptableReponse;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.ObjetInterneComptableReponse;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.ReglerConnecteurComptableCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ChargementComptableVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ConnecteurComptableVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.CorrespondanceVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.EnvoiComptableVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LigneRejeteeVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ObjetInterneVue;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Traduction des vues du connecteur financier (VF-27) en réponses de l'API, et des demandes en saisies. */
public final class ConnecteurFinancierMappeur {

    private ConnecteurFinancierMappeur() {
    }

    public static ReglerConnecteurComptableCommande.Saisie saisie(ConnecteurFinancierDemande demande) {
        return new ReglerConnecteurComptableCommande.Saisie(EchangesMappeur.texte(demande.protocole()),
                EchangesMappeur.texte(demande.adresse()), EchangesMappeur.texte(demande.jeton()), EchangesMappeur.texte(demande.secret()),
                Objects.requireNonNullElse(demande.capacites(), List.of()), new ReglerConnecteurComptableCommande.Cadences(
                Optional.ofNullable(demande.frequenceBudgetsHeures()), Optional.ofNullable(demande.frequenceFacturesHeures())),
                demande.actif());
    }

    public static ConnecteurFinancierReponse connecteur(ConnecteurComptableVue vue) {
        ConnecteurComptableVue.ReglageComptableVue reglage = vue.reglage();
        ConnecteurComptableVue.SanteComptableVue sante = vue.sante();
        return new ConnecteurFinancierReponse(new ConnecteurFinancierReponse.ReglageFinancierReponse(reglage.protocole(),
                reglage.adresse().orElse(null), reglage.jeton().orElse(null), reglage.secret().orElse(null), reglage.capacites(),
                reglage.cadences().budgetsHeures(), reglage.cadences().facturesHeures(), reglage.actif()),
                new ConnecteurFinancierReponse.SanteFinanciereReponse(sante.dernierSucces().orElse(null), sante.dernierEchec().orElse(null),
                        sante.dernierCode().orElse(null), sante.echecsConsecutifs(), sante.ouvertJusqua().orElse(null)),
                new ConnecteurFinancierReponse.ProchainsChargementsFinanciersReponse(vue.prochains().budgets().orElse(null),
                        vue.prochains().factures().orElse(null), vue.prochains().paiements().orElse(null)),
                new ConnecteurFinancierReponse.FraicheurFinanciereReponse(vue.fraicheur().dernierChargement().orElse(null),
                        vue.fraicheur().dernierEchec().orElse(null), vue.fraicheur().enRetard()), vue.version());
    }

    public static CorrespondanceComptableReponse correspondance(CorrespondanceVue vue) {
        return new CorrespondanceComptableReponse(vue.type(), vue.code(), vue.interne());
    }

    public static EnvoiComptableReponse envoi(EnvoiComptableVue vue) {
        EnvoiComptableVue.SuiviEnvoiVue suivi = vue.suivi();
        return new EnvoiComptableReponse(vue.id(), vue.type(), vue.fait(), vue.reference(), new EnvoiComptableReponse.SuiviEnvoiComptableReponse(
                suivi.etat(), suivi.essais(), suivi.prochainEssai().orElse(null), suivi.dernierCode().orElse(null), suivi.programmeLe(),
                suivi.envoyeLe().orElse(null)));
    }

    public static ChargementComptableReponse chargement(ChargementComptableVue vue) {
        ChargementComptableVue.CompteursChargementVue compteurs = vue.compteurs();
        return new ChargementComptableReponse(vue.id(), vue.type(), vue.declenchement(), vue.periode().debut(), vue.periode().fin(),
                vue.periode().complet(), vue.echec().orElse(null), new ChargementComptableReponse.CompteursChargementComptableReponse(compteurs.lues(),
                compteurs.importees(), compteurs.dejaPresentes(), compteurs.rejetees()));
    }

    public static LigneRejeteeComptableReponse rejet(LigneRejeteeVue vue) {
        return new LigneRejeteeComptableReponse(vue.rang(), vue.reference().orElse(null), vue.motif());
    }

    public static ObjetInterneComptableReponse objet(ObjetInterneVue vue) {
        return new ObjetInterneComptableReponse(vue.id(), vue.code(), vue.nom());
    }
}
