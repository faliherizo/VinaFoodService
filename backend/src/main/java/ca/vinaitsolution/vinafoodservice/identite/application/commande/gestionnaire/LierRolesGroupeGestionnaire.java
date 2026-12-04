package ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.LierRolesGroupeCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.service.RecalculRolesProvisionnes;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.GroupeProvisionne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.GroupeProvisionneIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.RoleIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.GroupeProvisionneRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.RoleRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.RoleId;

import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Lie des rôles du tenant à un groupe provisionné (ENF-09, ADR 0111) : chacun doit exister dans le tenant ; les rôles de fédération de
 * ses membres sont recalculés aussitôt. Journalisé (MT-05).
 */
public class LierRolesGroupeGestionnaire {

    public static final String CHAMP = "roleIds";
    public static final String OBLIGATOIRE = "identite.scim.roles-obligatoires";

    private final GroupeProvisionneRepository groupes;
    private final RoleRepository roles;
    private final RecalculRolesProvisionnes recalcul;

    public LierRolesGroupeGestionnaire(GroupeProvisionneRepository groupes, RoleRepository roles, RecalculRolesProvisionnes recalcul) {
        this.groupes = groupes;
        this.roles = roles;
        this.recalcul = recalcul;
    }

    @ModificationConfiguration(domaine = "identite.groupe-provisionne.roles", objet = "groupe")
    public void traiter(LierRolesGroupeCommande commande) {
        if (commande.roleIds() == null || commande.roleIds().stream().anyMatch(Objects::isNull)) {
            throw ValidationEchouee.surLeChamp(CHAMP, OBLIGATOIRE);
        }
        GroupeProvisionne groupe = groupes.charger(commande.locataire(), commande.groupe())
                .orElseThrow(GroupeProvisionneIntrouvable::new);
        Set<RoleId> lies = commande.roleIds().stream().map(RoleId::new).collect(Collectors.toUnmodifiableSet());
        groupe.lierRoles(lies);
        lies.forEach(role -> roles.charger(commande.locataire(), role).orElseThrow(RoleIntrouvable::new));
        groupes.mettreAJour(groupe);
        recalcul.recalculer(commande.locataire(), groupe.membres());
    }
}
