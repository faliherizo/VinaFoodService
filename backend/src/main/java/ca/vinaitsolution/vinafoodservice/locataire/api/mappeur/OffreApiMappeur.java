package ca.vinaitsolution.vinafoodservice.locataire.api.mappeur;

import ca.vinaitsolution.vinafoodservice.locataire.api.dto.AbonnementReponse;
import ca.vinaitsolution.vinafoodservice.locataire.api.dto.OffreDemande;
import ca.vinaitsolution.vinafoodservice.locataire.api.dto.OffreReponse;
import ca.vinaitsolution.vinafoodservice.locataire.api.dto.TarifReponse;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.CreerOffreCommande.ContenuOffre;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.AbonnementVue;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.OffreVue;

/** Offres et abonnements : demandes → commandes, vues → réponses (MT-10 b). */
public final class OffreApiMappeur {

    private OffreApiMappeur() {
    }

    public static ContenuOffre contenu(OffreDemande demande) {
        return new ContenuOffre(demande.nom(), demande.modulesInclus(), demande.modulesOptionnels(), demande.licencesIncluses(),
                demande.plafondLicences());
    }

    public static OffreReponse reponse(OffreVue vue) {
        return new OffreReponse(vue.id(), vue.code(), vue.nom(), vue.modulesInclus(), vue.modulesOptionnels(), vue.licencesIncluses(),
                vue.plafondLicences().orElse(null), new TarifReponse(vue.tarif().abonnement(), vue.tarif().licenceEnSus(), vue.tarif().modules()));
    }

    public static AbonnementReponse reponse(AbonnementVue vue) {
        return new AbonnementReponse(vue.offre().map(OffreApiMappeur::reponse).orElse(null), vue.licencesActives());
    }
}
