package ca.vinaitsolution.vinafoodservice.identite.api.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.OrganisationUtilisateurDemande;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.OrganisationUtilisateurReponse;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.AppartenanceVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.OrganisationUtilisateurVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CibleAppartenance;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.OrganisationPartenaireId;

/** Demande et réponse du rattachement d'un utilisateur (VF-01c, ADR 0201). */
public final class OrganisationUtilisateurMappeur {

    public static final String DONNEUR_ORDRE = "DONNEUR_ORDRE";
    public static final String ORGANISATION_PARTENAIRE = "ORGANISATION_PARTENAIRE";
    public static final String AUCUN = "AUCUN";
    /** Ni l'un ni l'autre, ou les deux : le donneur d'ordre ne se déduit jamais d'une absence. */
    public static final String RATTACHEMENT_INVALIDE = "identite.appartenance.rattachement-invalide";
    static final String CHAMP = "rattachement";

    private OrganisationUtilisateurMappeur() {
    }

    /** @throws ValidationEchouee sur {@code rattachement} sans exactement un de {@code donneurOrdre: true} ou {@code partenaireId} */
    public static CibleAppartenance cible(OrganisationUtilisateurDemande demande) {
        boolean donneurOrdre = Boolean.TRUE.equals(demande.donneurOrdre());
        boolean partenaire = demande.partenaireId() != null;
        if (donneurOrdre == partenaire) {
            throw ValidationEchouee.surLeChamp(CHAMP, RATTACHEMENT_INVALIDE);
        }
        return donneurOrdre ? new CibleAppartenance.DonneurDOrdre()
                : new CibleAppartenance.Partenaire(new OrganisationPartenaireId(demande.partenaireId()));
    }

    public static OrganisationUtilisateurReponse reponse(OrganisationUtilisateurVue vue) {
        return new OrganisationUtilisateurReponse(vue.enVigueur().map(OrganisationUtilisateurMappeur::rattachement).orElse(AUCUN),
                vue.enVigueur().flatMap(AppartenanceVue::partenaireId).orElse(null),
                vue.enVigueur().map(AppartenanceVue::debut).orElse(null),
                vue.historique().stream().map(periode -> new OrganisationUtilisateurReponse.Periode(rattachement(periode),
                        periode.partenaireId().orElse(null), periode.debut(), periode.fin().orElse(null))).toList());
    }

    private static String rattachement(AppartenanceVue periode) {
        return periode.donneurOrdre() ? DONNEUR_ORDRE : ORGANISATION_PARTENAIRE;
    }
}
