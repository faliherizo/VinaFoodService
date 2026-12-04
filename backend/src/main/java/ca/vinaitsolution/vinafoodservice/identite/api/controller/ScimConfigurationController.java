package ca.vinaitsolution.vinafoodservice.identite.api.controller;

import ca.vinaitsolution.vinafoodservice.identite.api.dto.ScimConfigurationReponse;
import ca.vinaitsolution.vinafoodservice.identite.application.critere.CriteresScim;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Capacités du point SCIM (RFC 7643 §5), lues par le client de provisionnement avant son premier cycle. */
@RestController
public class ScimConfigurationController {

    static final String SCHEMA = "urn:ietf:params:scim:schemas:core:2.0:ServiceProviderConfig";
    private static final ScimConfigurationReponse CAPACITES = new ScimConfigurationReponse(List.of(SCHEMA),
            new ScimConfigurationReponse.Capacite(true), new ScimConfigurationReponse.Volume(false, 0, 0),
            new ScimConfigurationReponse.Filtre(true, CriteresScim.NOMBRE_MAXIMUM), new ScimConfigurationReponse.Capacite(false),
            new ScimConfigurationReponse.Capacite(false), new ScimConfigurationReponse.Capacite(false),
            List.of(new ScimConfigurationReponse.Schema("oauthbearertoken", "Jeton porteur du tenant",
                    "Jeton SCIM émis par l'administration du tenant (ADR 0111)", true)));

    @GetMapping(value = "/scim/v2/ServiceProviderConfig", produces = ScimUtilisateursController.SCIM_JSON)
    public ScimConfigurationReponse capacites() {
        return CAPACITES;
    }
}
