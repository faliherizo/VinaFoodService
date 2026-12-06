package ca.vinaitsolution.vinafoodservice.integration.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.CorrespondanceComptableReponse;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.ObjetInterneComptableReponse;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.PageCorrespondancesComptablesDemande;
import ca.vinaitsolution.vinafoodservice.integration.api.mappeur.ConnecteurFinancierMappeur;
import ca.vinaitsolution.vinafoodservice.integration.api.mappeur.EchangesMappeur;
import ca.vinaitsolution.vinafoodservice.integration.api.mappeur.RepriseMappeur;
import ca.vinaitsolution.vinafoodservice.integration.application.mappeur.EchangesComptablesMappeur;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.ListerCorrespondancesComptablesRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.ListerObjetsInternesRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.ListerProtocolesComptablesRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.ListerCorrespondancesComptablesGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.ListerObjetsInternesGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.ListerProtocolesComptablesGestionnaire;
import io.swagger.v3.oas.annotations.Operation;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Référentiels du connecteur financier (VF-27) : stratégies offertes, correspondances du tenant et objets internes qu'une
 * correspondance peut désigner (sites, fournisseurs).
 */
@RestController
public class ReferentielsComptablesController {

    private final ContexteLocataire contexte;
    private final ListerProtocolesComptablesGestionnaire protocoles;
    private final ListerCorrespondancesComptablesGestionnaire correspondances;
    private final ListerObjetsInternesGestionnaire objets;

    public ReferentielsComptablesController(ContexteLocataire contexte, ListerProtocolesComptablesGestionnaire protocoles,
                                            ListerCorrespondancesComptablesGestionnaire correspondances, ListerObjetsInternesGestionnaire objets) {
        this.contexte = contexte;
        this.protocoles = protocoles;
        this.correspondances = correspondances;
        this.objets = objets;
    }

    @GetMapping(ConnecteurFinancierController.FINANCIER + "/protocoles")
    @Operation(operationId = "listerProtocolesComptables", summary = "Stratégies d'échange comptable offertes (VF-27)")
    public List<String> listerProtocolesComptables() {
        return protocoles.traiter(new ListerProtocolesComptablesRequete(contexte.locataireId()));
    }

    @GetMapping(CorrespondancesComptablesController.CORRESPONDANCES)
    @Operation(operationId = "listerCorrespondancesComptables", summary = "Correspondances entre codes du système comptable et objets "
            + "du tenant, par type et code (VF-27)")
    public PageReponse<CorrespondanceComptableReponse> listerCorrespondancesComptables(
            @ParameterObject @ModelAttribute PageCorrespondancesComptablesDemande demande) {
        return RepriseMappeur.page(correspondances.traiter(new ListerCorrespondancesComptablesRequete(contexte.locataireId(),
                EchangesMappeur.texte(demande.type()).map(EchangesComptablesMappeur::typeCorrespondance),
                RepriseMappeur.pagination(demande.page(), demande.taille()))), ConnecteurFinancierMappeur::correspondance);
    }

    @GetMapping(ConnecteurFinancierController.FINANCIER + "/objets-internes")
    @Operation(operationId = "listerObjetsInternesComptables", summary = "Sites ou fournisseurs du tenant qu'une correspondance peut "
            + "désigner (VF-27)")
    public List<ObjetInterneComptableReponse> listerObjetsInternesComptables(@RequestParam String type) {
        return objets.traiter(new ListerObjetsInternesRequete(contexte.locataireId(), EchangesComptablesMappeur.typeCorrespondance(type)))
                .stream().map(ConnecteurFinancierMappeur::objet).toList();
    }
}
