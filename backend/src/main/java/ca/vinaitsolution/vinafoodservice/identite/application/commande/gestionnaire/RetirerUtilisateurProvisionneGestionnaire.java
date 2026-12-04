package ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.RetirerUtilisateurProvisionneCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.service.DepotsProvisionnement;
import ca.vinaitsolution.vinafoodservice.identite.application.service.RecalculRolesProvisionnes;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.CompteProvisionne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.CompteProvisionneIntrouvable;

/**
 * Suppression d'un compte par le répertoire (ENF-08, ADR 0111) : le compte est désactivé, quitte ses groupes et perd ses rôles de
 * fédération ; il n'est plus servi par SCIM. Jamais effacé : le journal cite son sujet, l'effacement relève de la rétention.
 */
public class RetirerUtilisateurProvisionneGestionnaire {

    private final DepotsProvisionnement depots;
    private final RecalculRolesProvisionnes recalcul;

    public RetirerUtilisateurProvisionneGestionnaire(DepotsProvisionnement depots, RecalculRolesProvisionnes recalcul) {
        this.depots = depots;
        this.recalcul = recalcul;
    }

    @ModificationConfiguration(domaine = "identite.compte-provisionne.retirer", objet = "utilisateur")
    public void traiter(RetirerUtilisateurProvisionneCommande commande) {
        CompteProvisionne compte = depots.comptes().charger(commande.locataire(), commande.utilisateur())
                .orElseThrow(CompteProvisionneIntrouvable::new);
        depots.utilisateurs().charger(commande.locataire(), commande.utilisateur()).filter(Utilisateur::estActif)
                .ifPresent(utilisateur -> {
                    utilisateur.desactiver();
                    depots.utilisateurs().mettreAJour(utilisateur);
                });
        recalcul.retirer(commande.locataire(), commande.utilisateur());
        depots.comptes().retirer(compte);
    }
}
