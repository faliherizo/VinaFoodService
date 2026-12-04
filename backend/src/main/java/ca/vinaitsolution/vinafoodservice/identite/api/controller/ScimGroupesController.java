package ca.vinaitsolution.vinafoodservice.identite.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.ScimGroupeDemande;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.ScimGroupeReponse;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.ScimMembreDemande;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.ScimModificationDemande;
import ca.vinaitsolution.vinafoodservice.identite.api.mappeur.ScimMappeur;
import ca.vinaitsolution.vinafoodservice.identite.api.mappeur.ScimOperationsMappeur;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.ModifierGroupeProvisionneCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.ProvisionnerGroupeCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.RetirerGroupeProvisionneCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.ModifierGroupeProvisionneGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.ProvisionnerGroupeGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.RetirerGroupeProvisionneGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.LireGroupeProvisionneRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.LireGroupeProvisionneGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.service.MembresProvisionnes;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.GroupeProvisionneIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.GroupeProvisionneId;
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
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Groupes provisionnés par le répertoire du client (SCIM 2.0 {@code /Groups}, ENF-09, ADR 0111) : création, modification des membres
 * et du nom, suppression. Les rôles liés suivent chaque changement de membres.
 */
@RestController
@RequestMapping(value = ScimMappeur.GROUPES, produces = ScimUtilisateursController.SCIM_JSON)
public class ScimGroupesController {

    private final ProvisionnerGroupeGestionnaire provisionnement;
    private final ModifierGroupeProvisionneGestionnaire modification;
    private final RetirerGroupeProvisionneGestionnaire retrait;
    private final LireGroupeProvisionneGestionnaire lecture;

    public ScimGroupesController(ProvisionnerGroupeGestionnaire provisionnement, ModifierGroupeProvisionneGestionnaire modification,
                                 RetirerGroupeProvisionneGestionnaire retrait, LireGroupeProvisionneGestionnaire lecture) {
        this.provisionnement = provisionnement;
        this.modification = modification;
        this.retrait = retrait;
        this.lecture = lecture;
    }

    @PostMapping
    public ResponseEntity<ScimGroupeReponse> creer(@AuthenticationPrincipal LocataireId locataire,
                                                   @RequestBody ScimGroupeDemande demande) {
        GroupeProvisionneId id = provisionnement.traiter(new ProvisionnerGroupeCommande(locataire, demande.displayName(),
                demande.externalId(), membres(demande.members()), ScimUtilisateursController.ACTEUR));
        ScimGroupeReponse cree = lecture.traiter(new LireGroupeProvisionneRequete(locataire, id)).map(ScimMappeur::groupe)
                .orElseThrow(GroupeProvisionneIntrouvable::new);
        return ResponseEntity.created(URI.create(cree.meta().location())).body(cree);
    }

    @PatchMapping("/{id}")
    public ResponseEntity<Void> modifier(@AuthenticationPrincipal LocataireId locataire, @PathVariable String id,
                                         @RequestBody ScimModificationDemande demande) {
        modification.traiter(new ModifierGroupeProvisionneCommande(locataire, identifiant(id),
                ScimOperationsMappeur.operationsGroupe(demande), ScimUtilisateursController.ACTEUR));
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> retirer(@AuthenticationPrincipal LocataireId locataire, @PathVariable String id) {
        retrait.traiter(new RetirerGroupeProvisionneCommande(locataire, identifiant(id), ScimUtilisateursController.ACTEUR));
        return ResponseEntity.noContent().build();
    }

    static GroupeProvisionneId identifiant(String id) {
        return ScimMappeur.identifiant(id).map(GroupeProvisionneId::new).orElseThrow(GroupeProvisionneIntrouvable::new);
    }

    private static List<UUID> membres(List<ScimMembreDemande> membres) {
        return Optional.ofNullable(membres).orElse(List.of()).stream()
                .map(membre -> ScimMappeur.identifiant(membre.value())
                        .orElseThrow(() -> ValidationEchouee.surLeChamp(MembresProvisionnes.CHAMP, MembresProvisionnes.INCONNU)))
                .toList();
    }
}
