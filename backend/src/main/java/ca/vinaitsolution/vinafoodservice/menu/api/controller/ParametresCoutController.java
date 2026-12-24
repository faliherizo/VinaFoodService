package ca.vinaitsolution.vinafoodservice.menu.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.ParametresCoutDemande;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.ParametresCoutReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.mappeur.CoutMenuMappeur;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.RemplacerParametresCoutCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire.RemplacerParametresCoutGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.LireParametresCoutRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.LireParametresCoutGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.StrategiesCoutVue;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

/**
 * Stratégie du coût par convive du tenant (VF-89, EF-11, ADR 0005, 0204) : la lecture rend la version en {@code ETag} ; la
 * modification exige {@code If-Match} (428 sans version, 409 si elle est dépassée).
 */
@RestController
public class ParametresCoutController {

    static final String PARAMETRES = ReferencesMenuController.MENU + "/parametres-cout";
    static final String VERSION_LUE = "Version lue (ETag), étiquette forte : \"3\" ; \"0\" pour des paramètres jamais fixés";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final LireParametresCoutGestionnaire lecture;
    private final RemplacerParametresCoutGestionnaire remplacement;

    public ParametresCoutController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, LireParametresCoutGestionnaire lecture,
                                    RemplacerParametresCoutGestionnaire remplacement) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.lecture = lecture;
        this.remplacement = remplacement;
    }

    @GetMapping(PARAMETRES)
    @Operation(operationId = "lireParametresCout", summary = "Stratégie du coût par convive retenue, appliquée et offertes")
    public ResponseEntity<ParametresCoutReponse> lire() {
        StrategiesCoutVue vue = lecture.traiter(new LireParametresCoutRequete(contexte.locataireId()));
        return ResponseEntity.ok().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(new VersionAgregat(vue.retenue().version())))
                .body(CoutMenuMappeur.parametres(vue));
    }

    @PutMapping(PARAMETRES)
    @Operation(operationId = "remplacerParametresCout", summary = "Stratégie du coût par convive du tenant, sur la version lue")
    public ResponseEntity<Void> remplacer(@Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                                                  description = VERSION_LUE)
                                          // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                          @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond,
                                          @RequestBody ParametresCoutDemande demande) {
        long version = remplacement.traiter(new RemplacerParametresCoutCommande(contexte.locataireId(), demande.strategie(),
                VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond)), utilisateur.acteur())).version();
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(new VersionAgregat(version))).build();
    }
}
