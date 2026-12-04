package ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.RegistreLocataires;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.LierRolesGroupeCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.service.RecalculRolesProvisionnes;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.GroupeProvisionne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.GroupeProvisionneIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.RoleIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.politique.PolitiqueAttribution;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.GroupeProvisionneRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.RoleRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.UtilisateurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.RoleId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;

import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Lie des rôles du tenant à un groupe provisionné (ENF-09, ADR 0111) : chacun doit exister dans le tenant ; les rôles de fédération de
 * ses membres sont recalculés aussitôt. Un membre du groupe ne change pas les rôles de son propre groupe (ADR 0037, 422), hors
 * démarrage du tenant. Journalisé (MT-05).
 */
public class LierRolesGroupeGestionnaire {

    public static final String CHAMP = "roleIds";
    public static final String OBLIGATOIRE = "identite.scim.roles-obligatoires";

    private final GroupeProvisionneRepository groupes;
    private final RoleRepository roles;
    private final RecalculRolesProvisionnes recalcul;
    private final SeparationPouvoirs separation;

    public LierRolesGroupeGestionnaire(GroupeProvisionneRepository groupes, RoleRepository roles, RecalculRolesProvisionnes recalcul,
                                       SeparationPouvoirs separation) {
        this.groupes = groupes;
        this.roles = roles;
        this.recalcul = recalcul;
        this.separation = separation;
    }

    @ModificationConfiguration(domaine = "identite.groupe-provisionne.roles", objet = "groupe")
    public void traiter(LierRolesGroupeCommande commande) {
        if (commande.roleIds() == null || commande.roleIds().stream().anyMatch(Objects::isNull)) {
            throw ValidationEchouee.surLeChamp(CHAMP, OBLIGATOIRE);
        }
        GroupeProvisionne groupe = groupes.charger(commande.locataire(), commande.groupe())
                .orElseThrow(GroupeProvisionneIntrouvable::new);
        separation.verifier(commande, groupe);
        Set<RoleId> lies = commande.roleIds().stream().map(RoleId::new).collect(Collectors.toUnmodifiableSet());
        groupe.lierRoles(lies);
        lies.forEach(role -> roles.charger(commande.locataire(), role).orElseThrow(RoleIntrouvable::new));
        groupes.mettreAJour(groupe);
        recalcul.recalculer(commande.locataire(), groupe.membres());
    }

    /** Ce qu'il faut pour appliquer la séparation des pouvoirs : le demandeur parmi les utilisateurs, et le démarrage du tenant. */
    public record SeparationPouvoirs(UtilisateurRepository utilisateurs, RegistreLocataires registre) {

        void verifier(LierRolesGroupeCommande commande, GroupeProvisionne groupe) {
            LocataireId locataire = commande.locataire();
            String sujet = commande.demandeur().sujet();
            boolean membre = utilisateurs.parSujet(locataire, new SujetUtilisateur(sujet))
                    .filter(demandeur -> groupe.membres().contains(demandeur.id())).isPresent();
            PolitiqueAttribution.verifierLiaisonGroupe(membre, new PolitiqueAttribution.Demandeur(sujet,
                    registre.estAdministrateurInitial(locataire, sujet), utilisateurs.compterActifs(locataire)));
        }
    }
}
