package ca.vinaitsolution.vinafoodservice.synchronisation.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.LotSynchronisationDemande;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.LotSynchronisationReponse;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.mappeur.SynchronisationMappeur;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.commande.gestionnaire.SynchroniserLotGestionnaire;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Rejeu idempotent des saisies faites hors ligne sur la tablette (VF-15 ; EF-38, EF-58, ENF-15 ; ADR 0102, 0153). Un lot bien formé
 * rend toujours 200 avec le résultat de chaque saisie, dans l'ordre.
 */
@RestController
public class SynchronisationController {

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final SynchroniserLotGestionnaire lots;

    public SynchronisationController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, SynchroniserLotGestionnaire lots) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.lots = lots;
    }

    @PostMapping("/api/v1/synchronisation/lots")
    @Operation(operationId = "synchroniserLot",
            summary = "Rejoue dans l'ordre les saisies faites hors ligne : appliquée, doublon, conflit ou refusée, par saisie")
    public LotSynchronisationReponse synchroniser(@RequestBody LotSynchronisationDemande demande) {
        return SynchronisationMappeur.reponse(lots.traiter(SynchronisationMappeur.commande(contexte.locataireId(), demande,
                utilisateur.acteur())));
    }
}
