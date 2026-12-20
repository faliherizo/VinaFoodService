package ca.vinaitsolution.vinafoodservice.pilotage.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.AvisNonLusReponse;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.AvisNonLusRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.AvisNonLusGestionnaire;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Compteur de mes avis d'alertes non lus, lu par l'en-tête de l'application (VF-56, ADR 0184) : toute session du tenant, ses seuls
 * avis. Route dédiée plutôt que champ de la session : la session est mise en cache longtemps, le compteur change à chaque avis.
 */
@RestController
public class AvisNonLusController {

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final AvisNonLusGestionnaire compteur;

    public AvisNonLusController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, AvisNonLusGestionnaire compteur) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.compteur = compteur;
    }

    @GetMapping(AvisAlertesController.AVIS + "/non-lus")
    @Operation(operationId = "compterMesAvisAlertesNonLus", summary = "Nombre de mes avis d'alertes non lus, pour l'en-tête (EF-47)")
    public AvisNonLusReponse compter() {
        return new AvisNonLusReponse(compteur.traiter(new AvisNonLusRequete(contexte.locataireId(), utilisateur.acteur())).nonLus());
    }
}
