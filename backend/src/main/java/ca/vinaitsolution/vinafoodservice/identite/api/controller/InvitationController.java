package ca.vinaitsolution.vinafoodservice.identite.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.InvitationReponse;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.InviterUtilisateurCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.InviterUtilisateurGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.InvitationEmiseVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Invitation d'un compte à rattacher son identité externe (MT-12 a, CA-8). */
@RestController
@RequestMapping(UtilisateurController.CHEMIN + "/{id}/invitation")
public class InvitationController {

    private final ContexteLocataire contexte;
    private final InviterUtilisateurGestionnaire invitation;

    public InvitationController(ContexteLocataire contexte, InviterUtilisateurGestionnaire invitation) {
        this.contexte = contexte;
        this.invitation = invitation;
    }

    @PostMapping
    public ResponseEntity<InvitationReponse> inviter(@PathVariable UUID id) {
        InvitationEmiseVue emise = invitation.traiter(new InviterUtilisateurCommande(contexte.locataireId(), new UtilisateurId(id)));
        return ResponseEntity.status(HttpStatus.CREATED).cacheControl(CacheControl.noStore())
                .body(new InvitationReponse(emise.code(), emise.expireLe()));
    }
}
