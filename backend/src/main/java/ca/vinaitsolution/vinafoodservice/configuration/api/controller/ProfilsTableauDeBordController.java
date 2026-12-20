package ca.vinaitsolution.vinafoodservice.configuration.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.configuration.api.dto.IdentifiantProfilReponse;
import ca.vinaitsolution.vinafoodservice.configuration.api.dto.ProfilTableauDemande;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.ContenuProfilCommande;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.CreerProfilCompositionCommande;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.ModifierProfilCompositionCommande;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.RetirerProfilCompositionCommande;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.gestionnaire.CreerProfilCompositionGestionnaire;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.gestionnaire.ModifierProfilCompositionGestionnaire;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.gestionnaire.RetirerProfilCompositionGestionnaire;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.ProfilCompositionId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.Optional;
import java.util.UUID;

/**
 * Profils du tableau de bord du tenant (VF-52, EF-60, ADR 0180) : création, remplacement sur la version lue ({@code If-Match}) et
 * retrait ; la lecture passe par {@code GET /api/v1/configuration/tableau-de-bord}.
 */
@RestController
@RequestMapping(ProfilsTableauDeBordController.CHEMIN)
public class ProfilsTableauDeBordController {

    public static final String CHEMIN = "/api/v1/configuration/tableau-de-bord/profils";

    /** Gestionnaires des écritures. */
    @Component
    public record Ecritures(CreerProfilCompositionGestionnaire creation, ModifierProfilCompositionGestionnaire modification,
                            RetirerProfilCompositionGestionnaire retrait) {
    }

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final Ecritures ecritures;

    public ProfilsTableauDeBordController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, Ecritures ecritures) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.ecritures = ecritures;
    }

    @PostMapping
    @Operation(operationId = "creerProfilTableauDeBord", summary = "Crée un profil du tableau de bord : nom, priorité, rôles, indicateurs")
    public ResponseEntity<IdentifiantProfilReponse> creer(@RequestBody ProfilTableauDemande demande) {
        ProfilCompositionId cree = ecritures.creation().traiter(new CreerProfilCompositionCommande(contexte.locataireId(),
                contenu(demande), utilisateur.acteur()));
        return ResponseEntity.created(URI.create(CHEMIN + "/" + cree.valeur()))
                .header(HttpHeaders.ETAG, VersionTraducteur.etiquette(VersionAgregat.INITIALE)).body(new IdentifiantProfilReponse(cree.valeur()));
    }

    @PutMapping("/{id}")
    @Operation(operationId = "modifierProfilTableauDeBord", summary = "Remplace un profil du tableau de bord sur la version lue")
    public ResponseEntity<Void> modifier(@PathVariable UUID id,
                                         @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                                                 description = "Version lue du profil (\"0\" après sa création)")
                                         @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond,
                                         @RequestBody ProfilTableauDemande demande) {
        VersionAgregat version = ecritures.modification().traiter(new ModifierProfilCompositionCommande(contexte.locataireId(),
                new ProfilCompositionId(id), VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond)), contenu(demande),
                utilisateur.acteur()));
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(version)).build();
    }

    @PostMapping("/{id}/retrait")
    @Operation(operationId = "retirerProfilTableauDeBord", summary = "Retire un profil : ses rôles retrouvent la composition par défaut")
    public ResponseEntity<Void> retirer(@PathVariable UUID id) {
        ecritures.retrait().traiter(new RetirerProfilCompositionCommande(contexte.locataireId(), new ProfilCompositionId(id),
                utilisateur.acteur()));
        return ResponseEntity.noContent().build();
    }

    private static ContenuProfilCommande contenu(ProfilTableauDemande demande) {
        return new ContenuProfilCommande(demande.nom(), Optional.ofNullable(demande.priorite()), demande.roles(), demande.indicateurs());
    }
}
