package ca.vinaitsolution.vinafoodservice.integration.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.ChargementComptableReponse;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.EnvoiComptableReponse;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.LigneRejeteeComptableReponse;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.PageChargementsComptablesDemande;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.PageEnvoisComptablesDemande;
import ca.vinaitsolution.vinafoodservice.integration.api.mappeur.ConnecteurFinancierMappeur;
import ca.vinaitsolution.vinafoodservice.integration.api.mappeur.EchangesMappeur;
import ca.vinaitsolution.vinafoodservice.integration.api.mappeur.RepriseMappeur;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.ListerChargementsComptablesRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.ListerEnvoisComptablesRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.ListerRejetsChargementRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.ListerChargementsComptablesGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.ListerEnvoisComptablesGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.ListerRejetsChargementGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.ChargementComptableIntrouvable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ChargementComptableId;
import io.swagger.v3.oas.annotations.Operation;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Boîte d'envoi comptable (I7, I9) et chargements comptables avec leur quarantaine (I7, I8), du plus récent au plus ancien (VF-27).
 */
@RestController
public class JournalComptableController {

    private final ContexteLocataire contexte;
    private final ListerEnvoisComptablesGestionnaire envois;
    private final ListerChargementsComptablesGestionnaire chargements;
    private final ListerRejetsChargementGestionnaire rejets;

    public JournalComptableController(ContexteLocataire contexte, ListerEnvoisComptablesGestionnaire envois,
                                      ListerChargementsComptablesGestionnaire chargements, ListerRejetsChargementGestionnaire rejets) {
        this.contexte = contexte;
        this.envois = envois;
        this.chargements = chargements;
        this.rejets = rejets;
    }

    @GetMapping(ExploitationConnecteurFinancierController.ENVOIS)
    @Operation(operationId = "listerEnvoisComptables", summary = "Boîte d'envoi comptable : engagements et demandes de crédit ou de "
            + "charge, et leur état (VF-27)")
    public PageReponse<EnvoiComptableReponse> listerEnvoisComptables(@ParameterObject @ModelAttribute PageEnvoisComptablesDemande demande) {
        return RepriseMappeur.page(envois.traiter(new ListerEnvoisComptablesRequete(contexte.locataireId(),
                EchangesMappeur.etat(demande.etat()), RepriseMappeur.pagination(demande.page(), demande.taille()))),
                ConnecteurFinancierMappeur::envoi);
    }

    @GetMapping(ExploitationConnecteurFinancierController.CHARGEMENTS)
    @Operation(operationId = "listerChargementsComptables", summary = "Chargements des budgets, factures et paiements, leurs compteurs "
            + "et leur échec éventuel (VF-27)")
    public PageReponse<ChargementComptableReponse> listerChargementsComptables(
            @ParameterObject @ModelAttribute PageChargementsComptablesDemande demande) {
        return RepriseMappeur.page(chargements.traiter(new ListerChargementsComptablesRequete(contexte.locataireId(),
                RepriseMappeur.pagination(demande.page(), demande.taille()))), ConnecteurFinancierMappeur::chargement);
    }

    @GetMapping(ExploitationConnecteurFinancierController.CHARGEMENTS + "/{id}/rejets")
    @Operation(operationId = "listerRejetsChargementComptable", summary = "Lignes d'un chargement comptable mises en quarantaine et leur "
            + "motif (VF-27)")
    public PageReponse<LigneRejeteeComptableReponse> listerRejetsChargementComptable(@PathVariable UUID id,
            @ParameterObject @ModelAttribute PageChargementsComptablesDemande demande) {
        return RepriseMappeur.page(rejets.traiter(new ListerRejetsChargementRequete(contexte.locataireId(), new ChargementComptableId(id),
                RepriseMappeur.pagination(demande.page(), demande.taille()))).orElseThrow(ChargementComptableIntrouvable::new),
                ConnecteurFinancierMappeur::rejet);
    }
}
