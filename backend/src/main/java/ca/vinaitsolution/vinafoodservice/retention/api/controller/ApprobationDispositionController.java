package ca.vinaitsolution.vinafoodservice.retention.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.retention.api.dto.VolumeReponse;
import ca.vinaitsolution.vinafoodservice.retention.application.commande.ApprouverDispositionCommande;
import ca.vinaitsolution.vinafoodservice.retention.application.commande.gestionnaire.ApprouverDispositionGestionnaire;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Approbation, par une autre personne, puis exécution d'une disposition (MT-08 c, règle 4, CA-2). */
@RestController
public class ApprobationDispositionController {

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final ApprouverDispositionGestionnaire approbation;

    public ApprobationDispositionController(ContexteLocataire contexte, ContexteUtilisateur utilisateur,
                                            ApprouverDispositionGestionnaire approbation) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.approbation = approbation;
    }

    @PostMapping(DispositionController.CHEMIN + "/{id}/approbation")
    public VolumeReponse approuver(@PathVariable UUID id) {
        return new VolumeReponse(approbation.traiter(new ApprouverDispositionCommande(contexte.locataireId(), id, utilisateur.acteur())));
    }
}
