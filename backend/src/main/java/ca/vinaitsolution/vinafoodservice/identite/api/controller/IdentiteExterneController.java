package ca.vinaitsolution.vinafoodservice.identite.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.IdentifiantCreeReponse;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.IdentiteExterneReponse;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.RattachementDemande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.DetacherIdentiteCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.RattacherIdentiteCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.DetacherIdentiteGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.RattacherIdentiteGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.ListerIdentitesExternesRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.ListerIdentitesExternesGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.IdentiteExterneId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.UUID;

/** Identités externes d'un compte (MT-12 a, CA-8) : liste, rattachement et détachement par l'administrateur. */
@RestController
@RequestMapping(IdentiteExterneController.CHEMIN)
public class IdentiteExterneController {

    static final String CHEMIN = UtilisateurController.CHEMIN + "/{id}/identites";

    private final ContexteLocataire contexte;
    private final ListerIdentitesExternesGestionnaire liste;
    private final RattacherIdentiteGestionnaire rattachement;
    private final DetacherIdentiteGestionnaire detachement;

    public IdentiteExterneController(ContexteLocataire contexte, ListerIdentitesExternesGestionnaire liste,
                                     RattacherIdentiteGestionnaire rattachement, DetacherIdentiteGestionnaire detachement) {
        this.contexte = contexte;
        this.liste = liste;
        this.rattachement = rattachement;
        this.detachement = detachement;
    }

    @GetMapping
    @ReferentielBorne
    public List<IdentiteExterneReponse> lister(@PathVariable UUID id) {
        return liste.traiter(new ListerIdentitesExternesRequete(contexte.locataireId(), new UtilisateurId(id))).stream()
                .map(vue -> new IdentiteExterneReponse(vue.id(), vue.emetteur(), vue.sujetExterne())).toList();
    }

    @PostMapping
    public ResponseEntity<IdentifiantCreeReponse> rattacher(@PathVariable UUID id, @RequestBody RattachementDemande demande) {
        IdentiteExterneId creee = rattachement.traiter(new RattacherIdentiteCommande(contexte.locataireId(), new UtilisateurId(id),
                demande.sujetExterne()));
        return ResponseEntity.created(URI.create(UtilisateurController.CHEMIN + "/" + id + "/identites/" + creee.valeur()))
                .body(new IdentifiantCreeReponse(creee.valeur()));
    }

    @PostMapping("/{identiteId}/retrait")
    public ResponseEntity<Void> detacher(@PathVariable UUID id, @PathVariable UUID identiteId) {
        detachement.traiter(new DetacherIdentiteCommande(contexte.locataireId(), new UtilisateurId(id), new IdentiteExterneId(identiteId)));
        return ResponseEntity.noContent().build();
    }
}
