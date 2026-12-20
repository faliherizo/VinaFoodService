package ca.vinaitsolution.vinafoodservice.integration.api.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.AvisLivraisonDetailReponse;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.AvisLivraisonRecuReponse;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.AvisLivraisonReponse;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.ConnecteurFournisseurDemande;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.ConnecteurFournisseurReponse;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.EchangeFournisseurReponse;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.EnvoiBonReponse;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.FournisseurConnectableReponse;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.HotesAutorisesReponse;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.ResultatEchangeReponse;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.ReglerConnecteurCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.AvisDetailVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.AvisRecuVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.AvisResumeVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ConnecteurNommeVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ConnecteurVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.EcartVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.EchangeVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.EnvoiBonVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.FournisseurConnectableVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.HotesAutorisesVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ListePrixAppliqueeVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ResultatEchangeVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EtatEnvoi;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Traduction des vues des échanges fournisseurs (VF-28) en réponses de l'API, et des demandes en saisies. */
public final class EchangesMappeur {

    static final String ETAT_INVALIDE = "integration.echanges.etat-invalide";

    private EchangesMappeur() {
    }

    public static ReglerConnecteurCommande.Saisie saisie(ConnecteurFournisseurDemande demande) {
        return new ReglerConnecteurCommande.Saisie(Optional.ofNullable(demande.protocole()), Optional.ofNullable(demande.adresse()),
                Optional.ofNullable(demande.secret()), Objects.requireNonNullElse(demande.capacites(), List.of()),
                Optional.ofNullable(demande.frequenceHeures()), demande.actif());
    }

    /** @throws ValidationEchouee si l'état n'est pas un état d'envoi connu */
    public static Optional<EtatEnvoi> etat(String etat) {
        if (etat == null || etat.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(Arrays.stream(EtatEnvoi.values()).filter(connu -> connu.name().equals(etat)).findFirst()
                .orElseThrow(() -> ValidationEchouee.surLeChamp("etat", ETAT_INVALIDE)));
    }

    public static Optional<String> texte(String valeur) {
        return Optional.ofNullable(valeur).map(String::strip).filter(texte -> !texte.isEmpty());
    }

    public static ConnecteurFournisseurReponse connecteur(ConnecteurNommeVue nomme) {
        return connecteur(nomme.connecteur(), nomme.fournisseurCode(), nomme.fournisseurNom());
    }

    public static ConnecteurFournisseurReponse connecteur(ConnecteurVue vue, String code, String nom) {
        ConnecteurVue.Reglage reglage = vue.reglage();
        ConnecteurVue.Sante sante = vue.sante();
        return new ConnecteurFournisseurReponse(vue.fournisseur(), code, nom, new ConnecteurFournisseurReponse.ReglageConnecteurReponse(
                reglage.protocole(), reglage.adresse().orElse(null), reglage.secret().orElse(null), reglage.capacites(),
                reglage.frequenceHeures(), reglage.actif()), new ConnecteurFournisseurReponse.SanteConnecteurReponse(
                sante.dernierSucces().orElse(null), sante.dernierEchec().orElse(null), sante.dernierCode().orElse(null),
                sante.echecsConsecutifs(), sante.ouvertJusqua().orElse(null), sante.prochainTirage().orElse(null),
                sante.quarantaine()), vue.version());
    }

    public static FournisseurConnectableReponse fournisseur(FournisseurConnectableVue vue) {
        return new FournisseurConnectableReponse(vue.id(), vue.code(), vue.nom());
    }

    public static HotesAutorisesReponse hotes(HotesAutorisesVue vue) {
        return new HotesAutorisesReponse(vue.hotes(), vue.version());
    }

    public static EchangeFournisseurReponse echange(EchangeVue vue) {
        return new EchangeFournisseurReponse(vue.id(), vue.fournisseur(), vue.type(), vue.resultat(), vue.le(), vue.dureeMillisecondes(),
                vue.volume(), vue.quarantaine(), vue.code().orElse(null), vue.reference().orElse(null));
    }

    public static EnvoiBonReponse envoi(EnvoiBonVue vue) {
        EnvoiBonVue.Suivi suivi = vue.suivi();
        return new EnvoiBonReponse(vue.id(), vue.fournisseur(), vue.commande(), vue.numeroCommande(),
                new EnvoiBonReponse.SuiviEnvoiBonReponse(suivi.etat(), suivi.essais(), suivi.prochainEssai().orElse(null),
                        suivi.dernierCode().orElse(null), suivi.programmeLe(), suivi.envoyeLe().orElse(null)));
    }

    public static AvisLivraisonReponse avis(AvisResumeVue vue) {
        return new AvisLivraisonReponse(vue.id(), vue.numero(), vue.fournisseur(), new AvisLivraisonReponse.CommandeAvisLivraisonReponse(
                vue.commande().id(), vue.commande().numero(), vue.commande().site()), vue.recuLe(), vue.lignes());
    }

    public static AvisLivraisonDetailReponse detail(AvisDetailVue vue) {
        return new AvisLivraisonDetailReponse(avis(vue.avis()), vue.livraisonPrevue().orElse(null), vue.conforme(),
                vue.ecarts().stream().map(EchangesMappeur::ecart).toList());
    }

    static AvisLivraisonDetailReponse.EcartAvisLivraisonReponse ecart(EcartVue vue) {
        return new AvisLivraisonDetailReponse.EcartAvisLivraisonReponse(vue.type(), vue.commandee()
                .map(ligne -> new AvisLivraisonDetailReponse.LigneCommandeeAvisReponse(ligne.codeProduit(), ligne.denree(), ligne.format(),
                        ligne.quantite())).orElse(null), vue.annoncee()
                .map(ligne -> new AvisLivraisonDetailReponse.LigneAnnonceeAvisReponse(ligne.codeProduit(), ligne.quantite(),
                        ligne.lot().orElse(null), ligne.peremption().orElse(null)))
                .orElse(null), vue.difference());
    }

    public static ResultatEchangeReponse resultat(ResultatEchangeVue vue) {
        return new ResultatEchangeReponse(vue.type(), vue.resultat(), vue.code().orElse(null),
                vue.liste().map(EchangesMappeur::liste).orElse(null), vue.absentes());
    }

    private static ResultatEchangeReponse.ListePrixTireeReponse liste(ListePrixAppliqueeVue vue) {
        return new ResultatEchangeReponse.ListePrixTireeReponse(vue.liste(), vue.etat(), vue.lignes(), vue.enQuarantaine(), vue.enErreur());
    }

    public static AvisLivraisonRecuReponse recu(AvisRecuVue vue) {
        return new AvisLivraisonRecuReponse(vue.id(), vue.conforme(), vue.ecarts(), vue.dejaRecu());
    }
}
