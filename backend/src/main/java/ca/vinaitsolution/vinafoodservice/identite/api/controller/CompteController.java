package ca.vinaitsolution.vinafoodservice.identite.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteIdentiteExterne;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.IdentiteExterneVue;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.AcceptationDemande;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.CompteReponse;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.AccepterInvitationCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.AccepterInvitationGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.IdentiteExterneAbsente;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CodeInvitation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.ReferenceExterne;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Compte de la personne connectée (MT-12 a, CA-4, CA-8) : rattaché ou non, acceptation d'une invitation. */
@RestController
@RequestMapping("/api/v1/connexion")
public class CompteController {

    private final ContexteLocataire contexte;
    private final ContexteIdentiteExterne identite;
    private final AccepterInvitationGestionnaire acceptation;

    public CompteController(ContexteLocataire contexte, ContexteIdentiteExterne identite, AccepterInvitationGestionnaire acceptation) {
        this.contexte = contexte;
        this.identite = identite;
        this.acceptation = acceptation;
    }

    @GetMapping("/compte")
    public CompteReponse compte() {
        return new CompteReponse(identite.estRattachee());
    }

    @PostMapping("/invitation")
    public ResponseEntity<Void> accepter(@RequestBody AcceptationDemande demande) {
        IdentiteExterneVue externe = identite.identite().orElseThrow(IdentiteExterneAbsente::new);
        acceptation.traiter(new AccepterInvitationCommande(contexte.locataireId(),
                new ReferenceExterne(externe.emetteur(), externe.sujet()), new CodeInvitation(demande.code())));
        return ResponseEntity.noContent().build();
    }
}
