package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.identite.application.port.FederationLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.EtatJetonScimVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.GroupeRolesVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.ProtectionAdministrationVue;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot.GroupeProvisionneDepot;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot.JetonScimDepot;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot.ProtectionAdministrationDepot;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.enregistrement.GroupeDenombreEnregistrement;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.enregistrement.LiaisonGroupeEnregistrement;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Lectures de l'administration de la fédération (ADR 0111) : état du jeton (jamais l'empreinte), groupes et rôles, protection. */
@Component
public class FederationLectureAdaptateur implements FederationLecture {

    private final JetonScimDepot jetons;
    private final ProtectionAdministrationDepot protections;
    private final GroupeProvisionneDepot groupes;
    private final PorteeLocataire portee;

    public FederationLectureAdaptateur(JetonScimDepot jetons, ProtectionAdministrationDepot protections, GroupeProvisionneDepot groupes,
                                       PorteeLocataire portee) {
        this.jetons = jetons;
        this.protections = protections;
        this.groupes = groupes;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<EtatJetonScimVue> jeton(LocataireId locataire) {
        portee.appliquer(locataire);
        return jetons.etat(locataire.valeur());
    }

    @Override
    @Transactional(readOnly = true)
    public Page<GroupeRolesVue> groupes(LocataireId locataire, Pagination pagination) {
        portee.appliquer(locataire);
        org.springframework.data.domain.Page<GroupeDenombreEnregistrement> page = groupes.denombres(locataire.valeur(),
                PageRequest.of(pagination.page() - 1, pagination.taille()));
        List<UUID> identifiants = page.map(GroupeDenombreEnregistrement::id).getContent();
        Map<UUID, List<UUID>> roles = identifiants.isEmpty() ? Map.of()
                : LiaisonGroupeEnregistrement.parGroupe(groupes.rolesDes(locataire.valeur(), identifiants));
        return new Page<>(page.map(groupe -> new GroupeRolesVue(groupe.id(), groupe.nom(), groupe.membres(),
                roles.getOrDefault(groupe.id(), List.of()))).getContent(), pagination.page(), pagination.taille(), page.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ProtectionAdministrationVue> protection(LocataireId locataire) {
        portee.appliquer(locataire);
        return protections.vue(locataire.valeur());
    }
}
