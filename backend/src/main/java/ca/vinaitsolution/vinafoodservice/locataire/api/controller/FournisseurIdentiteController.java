package ca.vinaitsolution.vinafoodservice.locataire.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.api.dto.FournisseurIdentiteDemande;
import ca.vinaitsolution.vinafoodservice.locataire.api.dto.FournisseurIdentiteReponse;
import ca.vinaitsolution.vinafoodservice.locataire.api.mappeur.FournisseurIdentiteApiMappeur;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.DefinirFournisseurIdentiteCommande;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire.DefinirFournisseurIdentiteGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.LireFournisseurIdentiteRequete;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire.LireFournisseurIdentiteGestionnaire;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Fournisseur d'identité d'un tenant dans la console de la plateforme (MT-12 a). */
@RestController
@RequestMapping(LocataireController.CHEMIN + "/{id}/fournisseur-identite")
public class FournisseurIdentiteController {

    private final LireFournisseurIdentiteGestionnaire lecture;
    private final DefinirFournisseurIdentiteGestionnaire definition;

    public FournisseurIdentiteController(LireFournisseurIdentiteGestionnaire lecture, DefinirFournisseurIdentiteGestionnaire definition) {
        this.lecture = lecture;
        this.definition = definition;
    }

    @GetMapping
    public FournisseurIdentiteReponse lire(@PathVariable UUID id) {
        return new FournisseurIdentiteReponse(lecture.traiter(new LireFournisseurIdentiteRequete(new LocataireId(id)))
                .map(FournisseurIdentiteApiMappeur::reglage).orElse(null));
    }

    @PostMapping
    public ResponseEntity<Void> definir(@PathVariable UUID id, @RequestBody FournisseurIdentiteDemande demande) {
        definition.traiter(new DefinirFournisseurIdentiteCommande(new LocataireId(id), FournisseurIdentiteApiMappeur.saisie(demande)));
        return ResponseEntity.noContent().build();
    }
}
