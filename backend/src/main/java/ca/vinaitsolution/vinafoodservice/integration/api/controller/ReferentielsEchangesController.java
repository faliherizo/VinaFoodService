package ca.vinaitsolution.vinafoodservice.integration.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.FournisseurConnectableReponse;
import ca.vinaitsolution.vinafoodservice.integration.api.mappeur.EchangesMappeur;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.ListerFournisseursConnectablesRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.ListerProtocolesRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.ListerFournisseursConnectablesGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.ListerProtocolesGestionnaire;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Choix offerts au réglage d'un connecteur (VF-28) : stratégies d'échange déployées et fournisseurs du tenant. */
@RestController
public class ReferentielsEchangesController {

    private final ContexteLocataire contexte;
    private final ListerProtocolesGestionnaire protocoles;
    private final ListerFournisseursConnectablesGestionnaire fournisseurs;

    public ReferentielsEchangesController(ContexteLocataire contexte, ListerProtocolesGestionnaire protocoles,
                                          ListerFournisseursConnectablesGestionnaire fournisseurs) {
        this.contexte = contexte;
        this.protocoles = protocoles;
        this.fournisseurs = fournisseurs;
    }

    @GetMapping(ConnecteursFournisseursController.RACINE + "/protocoles")
    @Operation(operationId = "listerProtocolesEchanges", summary = "Stratégies d'échange offertes, par code (VF-28)")
    public List<String> listerProtocolesEchanges() {
        return protocoles.traiter(new ListerProtocolesRequete(contexte.locataireId()));
    }

    @GetMapping(ConnecteursFournisseursController.RACINE + "/fournisseurs-connectables")
    @Operation(operationId = "listerFournisseursConnectables", summary = "Fournisseurs du tenant auxquels un connecteur peut être "
            + "réglé, par code (VF-28)")
    public List<FournisseurConnectableReponse> listerFournisseursConnectables() {
        return fournisseurs.traiter(new ListerFournisseursConnectablesRequete(contexte.locataireId())).stream()
                .map(EchangesMappeur::fournisseur).toList();
    }
}
