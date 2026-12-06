package ca.vinaitsolution.vinafoodservice.integration.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.CorrespondanceComptableDemande;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.RetraitCorrespondanceDemande;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.DefinirCorrespondanceComptableCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.RetirerCorrespondanceComptableCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.DefinirCorrespondanceComptableGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.RetirerCorrespondanceComptableGestionnaire;
import io.swagger.v3.oas.annotations.Operation;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

/**
 * Correspondances du connecteur financier (VF-27 ; section « Correspondances » des intégrations) : un code du système comptable
 * (centre de coûts, fournisseur, article) désigne un site, un fournisseur ou une denrée du tenant. Définir remplace la désignation
 * existante du même code ; un même objet interne n'a qu'un code par type.
 */
@RestController
public class CorrespondancesComptablesController {

    static final String CORRESPONDANCES = ConnecteurFinancierController.FINANCIER + "/correspondances";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final DefinirCorrespondanceComptableGestionnaire definir;
    private final RetirerCorrespondanceComptableGestionnaire retirer;

    public CorrespondancesComptablesController(ContexteLocataire contexte, ContexteUtilisateur utilisateur,
                                               DefinirCorrespondanceComptableGestionnaire definir, RetirerCorrespondanceComptableGestionnaire retirer) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.definir = definir;
        this.retirer = retirer;
    }

    @PutMapping(CORRESPONDANCES)
    @Operation(operationId = "definirCorrespondanceComptable", summary = "Définit la correspondance d'un code du système comptable vers "
            + "un site, un fournisseur ou une denrée du tenant (VF-27)")
    public ResponseEntity<Void> definirCorrespondanceComptable(@RequestBody CorrespondanceComptableDemande demande) {
        definir.traiter(new DefinirCorrespondanceComptableCommande(contexte.locataireId(), demande.type(), demande.code(),
                Optional.ofNullable(demande.interne()), utilisateur.acteur()));
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping(CORRESPONDANCES)
    @Operation(operationId = "retirerCorrespondanceComptable", summary = "Retire la correspondance d'un code du système comptable "
            + "(VF-27)")
    public ResponseEntity<Void> retirerCorrespondanceComptable(@ParameterObject @ModelAttribute RetraitCorrespondanceDemande demande) {
        retirer.traiter(new RetirerCorrespondanceComptableCommande(contexte.locataireId(), demande.type(), demande.code(), utilisateur.acteur()));
        return ResponseEntity.noContent().build();
    }
}
