package ca.vinaitsolution.vinafoodservice.locataire.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.api.dto.DestructionDemande;
import ca.vinaitsolution.vinafoodservice.locataire.api.dto.DestructionReponse;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.ApprouverDestructionCommande;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.DemanderDestructionCommande;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire.ApprouverDestructionGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire.DemanderDestructionGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.LireDestructionRequete;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire.LireDestructionGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.DestructionVue;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.DestructionIntrouvable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Destruction d'un tenant (MT-09 b, ENF-029) : demande, approbation par une autre personne, attestation. */
@RestController
@RequestMapping(LocataireController.CHEMIN + "/{id}/destruction")
public class DestructionLocataireController {

    private final ContexteUtilisateur utilisateur;
    private final DemanderDestructionGestionnaire demande;
    private final ApprouverDestructionGestionnaire approbation;
    private final LireDestructionGestionnaire lecture;

    public DestructionLocataireController(ContexteUtilisateur utilisateur, DemanderDestructionGestionnaire demande,
                                          ApprouverDestructionGestionnaire approbation, LireDestructionGestionnaire lecture) {
        this.utilisateur = utilisateur;
        this.demande = demande;
        this.approbation = approbation;
        this.lecture = lecture;
    }

    @PostMapping
    public ResponseEntity<Void> demander(@PathVariable UUID id, @RequestBody DestructionDemande corps) {
        demande.traiter(new DemanderDestructionCommande(new LocataireId(id), corps.motif(), corps.codeConfirmation(), utilisateur.acteur()));
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @PostMapping("/approbation")
    public DestructionReponse approuver(@PathVariable UUID id) {
        approbation.traiter(new ApprouverDestructionCommande(new LocataireId(id), utilisateur.acteur()));
        return lire(id);
    }

    @GetMapping
    public DestructionReponse lire(@PathVariable UUID id) {
        return lecture.traiter(new LireDestructionRequete(new LocataireId(id))).map(DestructionLocataireController::reponse)
                .orElseThrow(DestructionIntrouvable::new);
    }

    private static DestructionReponse reponse(DestructionVue vue) {
        return new DestructionReponse(vue.demandeur(), vue.motif(), vue.demandeeLe(), vue.attestation().map(a -> new DestructionReponse
                .AttestationReponse(a.approbateur(), a.executeeLe(), a.decompte(), a.total(), a.sauvegardesExpirentLe(), a.empreinte()))
                .orElse(null));
    }
}
