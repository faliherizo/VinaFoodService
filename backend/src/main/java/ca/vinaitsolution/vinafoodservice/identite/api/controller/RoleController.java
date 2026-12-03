package ca.vinaitsolution.vinafoodservice.identite.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.IdentifiantCreeReponse;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.NouveauRoleDemande;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.RoleReponse;
import ca.vinaitsolution.vinafoodservice.identite.api.mappeur.AccesMappeur;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.CreerRoleCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.CreerRoleGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.ListerPermissionsConnuesRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.ListerRolesRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.ListerPermissionsConnuesGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.ListerRolesGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.RoleId;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

/** Rôles du tenant et permissions attribuables (MT-07). */
@RestController
@RequestMapping(RoleController.ACCES)
public class RoleController {

    static final String ACCES = "/api/v1/acces";

    private final ContexteLocataire contexte;
    private final CreerRoleGestionnaire creation;
    private final ListerRolesGestionnaire roles;
    private final ListerPermissionsConnuesGestionnaire permissions;

    public RoleController(ContexteLocataire contexte, CreerRoleGestionnaire creation, ListerRolesGestionnaire roles,
                          ListerPermissionsConnuesGestionnaire permissions) {
        this.contexte = contexte;
        this.creation = creation;
        this.roles = roles;
        this.permissions = permissions;
    }

    @GetMapping("/permissions")
    @ReferentielBorne
    public List<String> permissions() {
        return permissions.traiter(new ListerPermissionsConnuesRequete());
    }

    @GetMapping("/roles")
    @ReferentielBorne
    public List<RoleReponse> roles() {
        return roles.traiter(new ListerRolesRequete(contexte.locataireId())).stream().map(AccesMappeur::role).toList();
    }

    @PostMapping("/roles")
    public ResponseEntity<IdentifiantCreeReponse> creer(@RequestBody NouveauRoleDemande demande) {
        RoleId id = creation.traiter(new CreerRoleCommande(contexte.locataireId(), demande.code(), demande.nom(),
                demande.permissions()));
        return ResponseEntity.created(URI.create(ACCES + "/roles/" + id.valeur())).body(new IdentifiantCreeReponse(id.valeur()));
    }
}
