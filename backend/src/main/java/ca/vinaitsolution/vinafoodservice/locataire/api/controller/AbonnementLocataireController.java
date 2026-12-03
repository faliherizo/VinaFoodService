package ca.vinaitsolution.vinafoodservice.locataire.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.api.dto.AbonnementDemande;
import ca.vinaitsolution.vinafoodservice.locataire.api.dto.AbonnementReponse;
import ca.vinaitsolution.vinafoodservice.locataire.api.mappeur.OffreApiMappeur;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.AttribuerOffreCommande;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire.AttribuerOffreGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.LireAbonnementRequete;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire.LireAbonnementGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.LocataireIntrouvable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Abonnement d'un tenant dans la console de la plateforme (MT-10 b) : offre souscrite, licences, attribution d'une offre. */
@RestController
@RequestMapping(LocataireController.CHEMIN + "/{id}/abonnement")
public class AbonnementLocataireController {

    private final LireAbonnementGestionnaire lecture;
    private final AttribuerOffreGestionnaire attribution;

    public AbonnementLocataireController(LireAbonnementGestionnaire lecture, AttribuerOffreGestionnaire attribution) {
        this.lecture = lecture;
        this.attribution = attribution;
    }

    @GetMapping
    public AbonnementReponse lire(@PathVariable UUID id) {
        return lecture.traiter(new LireAbonnementRequete(new LocataireId(id))).map(OffreApiMappeur::reponse)
                .orElseThrow(LocataireIntrouvable::new);
    }

    @PostMapping
    public ResponseEntity<Void> attribuer(@PathVariable UUID id, @RequestBody AbonnementDemande demande) {
        attribution.traiter(new AttribuerOffreCommande(new LocataireId(id), demande.offre()));
        return ResponseEntity.noContent().build();
    }
}
