package ca.vinaitsolution.vinafoodservice.identite.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.ScimModificationDemande;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.ScimUtilisateurDemande;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.ScimUtilisateurReponse;
import ca.vinaitsolution.vinafoodservice.identite.api.mappeur.ScimMappeur;
import ca.vinaitsolution.vinafoodservice.identite.api.mappeur.ScimOperationsMappeur;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.ModifierUtilisateurProvisionneCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.ProvisionnerUtilisateurCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.RetirerUtilisateurProvisionneCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.ModifierUtilisateurProvisionneGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.ProvisionnerUtilisateurGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.RetirerUtilisateurProvisionneGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.LireUtilisateurProvisionneRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.LireUtilisateurProvisionneGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.CompteProvisionneIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.Optional;

/**
 * Comptes provisionnés par le répertoire du client (SCIM 2.0 {@code /Users}, ENF-08, ADR 0111) : création, modification,
 * suppression (désactivation). Le tenant est celui du jeton SCIM ; un compte d'un autre tenant rend 404.
 */
@RestController
@RequestMapping(value = ScimMappeur.UTILISATEURS, produces = ScimUtilisateursController.SCIM_JSON)
public class ScimUtilisateursController {

    public static final String SCIM_JSON = "application/scim+json";
    /** Acteur consigné au journal de configuration pour les actes du répertoire du client. */
    static final Acteur ACTEUR = new Acteur("scim");

    private final ProvisionnerUtilisateurGestionnaire provisionnement;
    private final ModifierUtilisateurProvisionneGestionnaire modification;
    private final RetirerUtilisateurProvisionneGestionnaire retrait;
    private final LireUtilisateurProvisionneGestionnaire lecture;

    public ScimUtilisateursController(ProvisionnerUtilisateurGestionnaire provisionnement,
                                      ModifierUtilisateurProvisionneGestionnaire modification,
                                      RetirerUtilisateurProvisionneGestionnaire retrait, LireUtilisateurProvisionneGestionnaire lecture) {
        this.provisionnement = provisionnement;
        this.modification = modification;
        this.retrait = retrait;
        this.lecture = lecture;
    }

    @PostMapping
    public ResponseEntity<ScimUtilisateurReponse> creer(@AuthenticationPrincipal LocataireId locataire,
                                                        @RequestBody ScimUtilisateurDemande demande) {
        UtilisateurId id = provisionnement.traiter(new ProvisionnerUtilisateurCommande(locataire, demande.userName(),
                ScimMappeur.nomAffiche(demande), demande.externalId(), !Boolean.FALSE.equals(demande.active()), ACTEUR));
        ScimUtilisateurReponse cree = lire(locataire, id);
        return ResponseEntity.created(URI.create(cree.meta().location())).body(cree);
    }

    @PatchMapping("/{id}")
    public ScimUtilisateurReponse modifier(@AuthenticationPrincipal LocataireId locataire, @PathVariable String id,
                                           @RequestBody ScimModificationDemande demande) {
        UtilisateurId utilisateur = identifiant(id);
        modification.traiter(new ModifierUtilisateurProvisionneCommande(locataire, utilisateur,
                ScimOperationsMappeur.changements(demande), ACTEUR));
        return lire(locataire, utilisateur);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> retirer(@AuthenticationPrincipal LocataireId locataire, @PathVariable String id) {
        retrait.traiter(new RetirerUtilisateurProvisionneCommande(locataire, identifiant(id), ACTEUR));
        return ResponseEntity.noContent().build();
    }

    private ScimUtilisateurReponse lire(LocataireId locataire, UtilisateurId id) {
        return lecture.traiter(new LireUtilisateurProvisionneRequete(locataire, id)).map(ScimMappeur::utilisateur)
                .orElseThrow(CompteProvisionneIntrouvable::new);
    }

    static UtilisateurId identifiant(String id) {
        return ScimMappeur.identifiant(id).map(UtilisateurId::new).orElseThrow(CompteProvisionneIntrouvable::new);
    }

    /** Pour la lecture : un identifiant mal formé ne désigne aucun compte. */
    static Optional<UtilisateurId> identifiantLu(String id) {
        return ScimMappeur.identifiant(id).map(UtilisateurId::new);
    }
}
