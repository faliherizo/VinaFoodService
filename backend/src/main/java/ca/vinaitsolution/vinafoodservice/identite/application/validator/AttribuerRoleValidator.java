package ca.vinaitsolution.vinafoodservice.identite.application.validator;

import ca.vinaitsolution.vinafoodservice.commun.application.port.RegistreLocataires;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.AttribuerRoleCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.port.InstallationsDuTenant;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Role;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.UtilisateurIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.politique.PolitiqueAttribution;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.RoleRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.UtilisateurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PorteeAttribution;

/**
 * Utilisateur du tenant (404), rôle du tenant (400 sur {@code roleId}), installation active du tenant (400 sur
 * {@code installationId}) — MT-07, règle 3 ; rôle attribué par une autre personne (422, ADR 0037).
 */
public class AttribuerRoleValidator {

    static final String ROLE_INCONNU = "identite.attribution.role-inconnu";
    static final String INSTALLATION_INCONNUE = "identite.attribution.installation-inconnue";

    private final UtilisateurRepository utilisateurs;
    private final RoleRepository roles;
    private final InstallationsDuTenant installations;
    private final RegistreLocataires registre;

    public AttribuerRoleValidator(UtilisateurRepository utilisateurs, RoleRepository roles,
                                  InstallationsDuTenant installations, RegistreLocataires registre) {
        this.utilisateurs = utilisateurs;
        this.roles = roles;
        this.installations = installations;
        this.registre = registre;
    }

    public AttributionValidee valider(AttribuerRoleCommande commande) {
        Utilisateur utilisateur = utilisateurs.charger(commande.locataire(), commande.utilisateur())
                .orElseThrow(UtilisateurIntrouvable::new);
        PolitiqueAttribution.verifier(utilisateur, demandeur(commande));
        Role role = roles.charger(commande.locataire(), commande.role())
                .orElseThrow(() -> ValidationEchouee.surLeChamp("roleId", ROLE_INCONNU));
        boolean installationInconnue = commande.installation()
                .filter(id -> !installations.estActive(commande.locataire(), id.toString())).isPresent();
        if (installationInconnue) {
            throw ValidationEchouee.surLeChamp("installationId", INSTALLATION_INCONNUE);
        }
        return new AttributionValidee(utilisateur, role, new PorteeAttribution(commande.installation()));
    }

    private PolitiqueAttribution.Demandeur demandeur(AttribuerRoleCommande commande) {
        String sujet = commande.demandeur().sujet();
        return new PolitiqueAttribution.Demandeur(sujet, registre.estAdministrateurInitial(commande.locataire(), sujet),
                utilisateurs.compterActifs(commande.locataire()));
    }

    /** Attribution valide, prête à enregistrer. */
    public record AttributionValidee(Utilisateur utilisateur, Role role, PorteeAttribution portee) {
    }
}
