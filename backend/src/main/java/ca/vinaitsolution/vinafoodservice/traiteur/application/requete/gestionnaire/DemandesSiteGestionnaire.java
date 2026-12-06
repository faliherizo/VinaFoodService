package ca.vinaitsolution.vinafoodservice.traiteur.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.port.AnnuaireAuteurs;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.critere.CriteresDemandes;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.DemandesLecture;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.DemandesSiteRequete;
import ca.vinaitsolution.vinafoodservice.traiteur.application.service.PorteeTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.DemandeSiteVue;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.exception.SiteIntrouvable;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.EtatDemandeTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.PermissionTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.SiteId;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;

/**
 * Demandes d'un site de la portée de lecture (sinon 404), dans les états demandés (tous par défaut), avec le nom affiché du
 * demandeur — que seule la personne qui examine ou lit les demandes du site voit.
 */
public class DemandesSiteGestionnaire {

    static final String SITE_REQUIS = "traiteur.site-requis";
    static final String ETAT_INCONNU = "traiteur.etat-inconnu";

    private final DemandesLecture demandes;
    private final PorteeTraiteur portee;
    private final AnnuaireAuteurs annuaire;

    public DemandesSiteGestionnaire(DemandesLecture demandes, PorteeTraiteur portee, AnnuaireAuteurs annuaire) {
        this.demandes = demandes;
        this.portee = portee;
        this.annuaire = annuaire;
    }

    public Page<DemandeSiteVue> traiter(DemandesSiteRequete requete) {
        ErreursValidation erreurs = new ErreursValidation();
        if (requete.siteId().isEmpty()) {
            erreurs.ajouter("siteId", SITE_REQUIS);
        }
        Optional<Set<EtatDemandeTraiteur>> etats = etats(requete, erreurs);
        erreurs.verifier();
        if (portee.site(requete.locataire(), requete.siteId(), PermissionTraiteur.LIRE).isEmpty()) {
            throw new SiteIntrouvable();
        }
        return demandes.duSite(requete.locataire(), new CriteresDemandes(new SiteId(requete.siteId().orElseThrow()), etats.orElseThrow()),
                requete.pagination()).convertir(demande -> new DemandeSiteVue(demande,
                annuaire.nomAffiche(requete.locataire(), new Acteur(demande.depot().demandeur()))));
    }

    private static Optional<Set<EtatDemandeTraiteur>> etats(DemandesSiteRequete requete, ErreursValidation erreurs) {
        if (requete.etats().isEmpty()) {
            return Optional.of(EnumSet.allOf(EtatDemandeTraiteur.class));
        }
        boolean sontConnus = requete.etats().stream().allMatch(nom -> Arrays.stream(EtatDemandeTraiteur.values())
                .anyMatch(etat -> etat.name().equals(nom)));
        if (!sontConnus) {
            erreurs.ajouter("etats", ETAT_INCONNU);
            return Optional.empty();
        }
        return Optional.of(Set.copyOf(requete.etats().stream().map(EtatDemandeTraiteur::valueOf).toList()));
    }
}
