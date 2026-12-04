package ca.vinaitsolution.vinafoodservice.identite.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.GroupeProvisionneReponse;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.RolesGroupeDemande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.LierRolesGroupeCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.LierRolesGroupeGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.ListerRolesGroupesRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.ListerRolesGroupesGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.GroupeRolesVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.GroupeProvisionneId;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Groupes provisionnés du tenant et rôles qui leur sont liés (ENF-09, ADR 0111) : l'administration lie les rôles. */
@RestController
@RequestMapping(GroupeProvisionneController.CHEMIN)
public class GroupeProvisionneController {

    static final String CHEMIN = RoleController.ACCES + "/groupes-provisionnes";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final ListerRolesGroupesGestionnaire liste;
    private final LierRolesGroupeGestionnaire liaison;

    public GroupeProvisionneController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, ListerRolesGroupesGestionnaire liste,
                                       LierRolesGroupeGestionnaire liaison) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.liste = liste;
        this.liaison = liaison;
    }

    @GetMapping
    public PageReponse<GroupeProvisionneReponse> lister(@RequestParam(defaultValue = "1") int page,
                                                        @RequestParam(defaultValue = "" + Pagination.TAILLE_PAR_DEFAUT) int taille) {
        Page<GroupeProvisionneReponse> lue = liste.traiter(new ListerRolesGroupesRequete(contexte.locataireId(),
                new Pagination(page, taille))).convertir(GroupeProvisionneController::reponse);
        return new PageReponse<>(lue.elements(), lue.page(), lue.taille(), lue.total(), lue.totalPages());
    }

    @PutMapping("/{id}/roles")
    public ResponseEntity<Void> lierRoles(@PathVariable UUID id, @RequestBody RolesGroupeDemande demande) {
        liaison.traiter(new LierRolesGroupeCommande(contexte.locataireId(), utilisateur.acteur(), new GroupeProvisionneId(id), demande.roleIds()));
        return ResponseEntity.noContent().build();
    }

    private static GroupeProvisionneReponse reponse(GroupeRolesVue vue) {
        return new GroupeProvisionneReponse(vue.id(), vue.nom(), vue.nombreMembres(), vue.roleIds());
    }
}
