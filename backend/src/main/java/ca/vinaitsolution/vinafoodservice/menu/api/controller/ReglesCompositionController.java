package ca.vinaitsolution.vinafoodservice.menu.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.AccordDemande;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.IdentifiantCreeReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.RegleDemande;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.RegleReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.mappeur.CompositionMenuMappeur;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.DefinirRegleCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire.DefinirRegleGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.ListerReglesRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.ListerReglesGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.RegleEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RegleId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Règles de composition du tenant (VF-08, CA-5 ; ADR 0119) : la création rend la version 0 en {@code ETag} ; la modification
 * exige {@code If-Match} (428 sans version, 409 si elle est dépassée).
 */
@RestController
public class ReglesCompositionController {

    static final String REGLES = ReferencesMenuController.MENU + "/regles";
    static final String VERSION_LUE = "Version lue (ETag), étiquette forte : \"3\"";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final ListerReglesGestionnaire liste;
    private final DefinirRegleGestionnaire definition;

    public ReglesCompositionController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, ListerReglesGestionnaire liste,
                                       DefinirRegleGestionnaire definition) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.liste = liste;
        this.definition = definition;
    }

    @GetMapping(REGLES)
    @ReferentielBorne
    @Operation(operationId = "listerReglesComposition", summary = "Règles de composition du tenant (au plus 30)")
    public List<RegleReponse> listerRegles() {
        return liste.traiter(new ListerReglesRequete(contexte.locataireId())).stream().map(CompositionMenuMappeur::regle).toList();
    }

    @PostMapping(REGLES)
    @Operation(operationId = "creerRegleComposition", summary = "Nouvelle règle de composition, à la version 0")
    public ResponseEntity<IdentifiantCreeReponse> creerRegle(@RequestBody RegleDemande demande) {
        RegleEnregistreeVue creee = definition.traiter(new DefinirRegleCommande(contexte.locataireId(), Optional.empty(),
                saisie(demande), VersionAgregat.INITIALE, utilisateur.acteur()));
        return ResponseEntity.created(URI.create(REGLES + "/" + creee.valeur()))
                .header(HttpHeaders.ETAG, VersionTraducteur.etiquette(new VersionAgregat(creee.version())))
                .body(new IdentifiantCreeReponse(creee.valeur()));
    }

    @PutMapping(REGLES + "/{id}")
    @Operation(operationId = "modifierRegleComposition", summary = "Règle de composition, sur la version lue")
    public ResponseEntity<Void> modifierRegle(@PathVariable UUID id,
                                              @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                                                      description = VERSION_LUE)
                                              // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                              @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond,
                                              @RequestBody RegleDemande demande) {
        RegleEnregistreeVue modifiee = definition.traiter(new DefinirRegleCommande(contexte.locataireId(), Optional.of(new RegleId(id)),
                saisie(demande), VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond)), utilisateur.acteur()));
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(new VersionAgregat(modifiee.version())))
                .build();
    }

    private static DefinirRegleCommande.Saisie saisie(RegleDemande demande) {
        RegleDemande.Parametres parametres = Optional.ofNullable(demande.parametres())
                .orElseGet(() -> new RegleDemande.Parametres(null, null, null, null, null));
        return new DefinirRegleCommande.Saisie(demande.strategie(), new DefinirRegleCommande.Parametres(
                new HashSet<>(liste(parametres.familles())),
                liste(parametres.accords()).stream().map(ReglesCompositionController::accord).toList(),
                Optional.ofNullable(parametres.seuil()), new HashSet<>(liste(parametres.typesRepas())),
                new HashSet<>(liste(parametres.typesPlat()))), demande.severite(), demande.estActive(),
                Optional.ofNullable(demande.typeSiteId()));
    }

    /**
     * Jamais nul : un élément nul d'une liste du corps est ignoré à la lecture (écart E-09, {@code ConfigurationCommune}) ; une liste
     * devenue vide est refusée sur {@code parametres.accords}.
     */
    private static DefinirRegleCommande.AccordSaisi accord(AccordDemande accord) {
        return new DefinirRegleCommande.AccordSaisi(accord.premiere(), accord.seconde());
    }

    private static <T> List<T> liste(List<T> valeurs) {
        return Optional.ofNullable(valeurs).orElse(List.of());
    }
}
