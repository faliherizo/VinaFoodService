package ca.vinaitsolution.vinafoodservice.integration.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.EchangeFournisseurReponse;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.EnvoiBonReponse;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.PageEchangesDemande;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.PageEnvoisBonsDemande;
import ca.vinaitsolution.vinafoodservice.integration.api.mappeur.EchangesMappeur;
import ca.vinaitsolution.vinafoodservice.integration.api.mappeur.RepriseMappeur;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.RelancerEnvoiCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.RelancerEnvoiGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.ListerEchangesRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.ListerEnvoisBonsRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.ListerEchangesGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.ListerEnvoisBonsGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EnvoiBonId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FournisseurId;
import io.swagger.v3.oas.annotations.Operation;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;
import java.util.UUID;

/**
 * Journal des échanges fournisseurs (requêtes et réponses résumées, sans secret ni donnée personnelle) et état des envois de bons par
 * API (EF-37), avec relance d'un envoi abandonné après ses essais bornés.
 */
@RestController
public class JournalEchangesController {

    static final String ENVOIS = ConnecteursFournisseursController.RACINE + "/envois-bons";

    private final ContexteLocataire contexte;
    private final ListerEchangesGestionnaire echanges;
    private final ListerEnvoisBonsGestionnaire envois;
    private final RelancerEnvoiGestionnaire relancer;

    public JournalEchangesController(ContexteLocataire contexte, ListerEchangesGestionnaire echanges, ListerEnvoisBonsGestionnaire envois,
                                     RelancerEnvoiGestionnaire relancer) {
        this.contexte = contexte;
        this.echanges = echanges;
        this.envois = envois;
        this.relancer = relancer;
    }

    @GetMapping(ConnecteursFournisseursController.RACINE + "/echanges")
    @Operation(operationId = "listerEchangesFournisseurs", summary = "Journal des échanges fournisseurs, du plus récent au plus ancien "
            + "(VF-28)")
    public PageReponse<EchangeFournisseurReponse> listerEchangesFournisseurs(@ParameterObject @ModelAttribute PageEchangesDemande demande) {
        return RepriseMappeur.page(echanges.traiter(new ListerEchangesRequete(contexte.locataireId(),
                Optional.ofNullable(demande.fournisseur()).map(FournisseurId::new),
                RepriseMappeur.pagination(demande.page(), demande.taille()))), EchangesMappeur::echange);
    }

    @GetMapping(ENVOIS)
    @Operation(operationId = "listerEnvoisBons", summary = "Envois des bons de commande par API et leur état (EF-37)")
    public PageReponse<EnvoiBonReponse> listerEnvoisBons(@ParameterObject @ModelAttribute PageEnvoisBonsDemande demande) {
        return RepriseMappeur.page(envois.traiter(new ListerEnvoisBonsRequete(contexte.locataireId(), EchangesMappeur.etat(demande.etat()),
                RepriseMappeur.pagination(demande.page(), demande.taille()))), EchangesMappeur::envoi);
    }

    @PostMapping(ENVOIS + "/{id}/relance")
    @Operation(operationId = "relancerEnvoiBon", summary = "Relance un envoi de bon abandonné ; il repart pour ses essais bornés "
            + "(EF-37)")
    public ResponseEntity<Void> relancerEnvoiBon(@PathVariable UUID id) {
        relancer.traiter(new RelancerEnvoiCommande(contexte.locataireId(), new EnvoiBonId(id)));
        return ResponseEntity.noContent().build();
    }
}
