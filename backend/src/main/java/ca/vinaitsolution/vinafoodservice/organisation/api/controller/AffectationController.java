package ca.vinaitsolution.vinafoodservice.organisation.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.organisation.api.dto.AffectationReponse;
import ca.vinaitsolution.vinafoodservice.organisation.api.dto.FinAffectationDemande;
import ca.vinaitsolution.vinafoodservice.organisation.api.dto.IdentifiantCreeReponse;
import ca.vinaitsolution.vinafoodservice.organisation.api.dto.NouvelleAffectationDemande;
import ca.vinaitsolution.vinafoodservice.organisation.api.mappeur.PartenaireMappeur;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.AffecterPartenaireCommande;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.TerminerAffectationCommande;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.gestionnaire.AffecterPartenaireGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.gestionnaire.TerminerAffectationGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.application.requete.ListerAffectationsRequete;
import ca.vinaitsolution.vinafoodservice.organisation.application.requete.gestionnaire.ListerAffectationsGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.AffectationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PartenaireId;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Affectations d'un partenaire aux sites : liste, affectation et fin (VF-01b, CA-2 à CA-5). */
@RestController
@RequestMapping(PartenaireController.CHEMIN + "/{partenaire}/affectations")
public class AffectationController {

    private final ContexteLocataire contexte;
    private final ListerAffectationsGestionnaire liste;
    private final AffecterPartenaireGestionnaire affectation;
    private final TerminerAffectationGestionnaire fin;

    public AffectationController(ContexteLocataire contexte, ListerAffectationsGestionnaire liste,
                                 AffecterPartenaireGestionnaire affectation, TerminerAffectationGestionnaire fin) {
        this.contexte = contexte;
        this.liste = liste;
        this.affectation = affectation;
        this.fin = fin;
    }

    @GetMapping
    @ReferentielBorne
    public List<AffectationReponse> lister(@PathVariable UUID partenaire) {
        return liste.traiter(new ListerAffectationsRequete(contexte.locataireId(), new PartenaireId(partenaire)))
                .stream().map(PartenaireMappeur::affectation).toList();
    }

    @PostMapping
    public ResponseEntity<IdentifiantCreeReponse> affecter(@PathVariable UUID partenaire, @RequestBody NouvelleAffectationDemande demande) {
        AffectationId id = affectation.traiter(new AffecterPartenaireCommande(contexte.locataireId(),
                new PartenaireId(partenaire), Optional.ofNullable(demande.installationId()).map(InstallationId::new),
                new AffecterPartenaireCommande.Periode(Optional.ofNullable(demande.debut()), Optional.ofNullable(demande.fin()))));
        return ResponseEntity.created(URI.create(PartenaireController.CHEMIN + "/" + partenaire + "/affectations/" + id.valeur()))
                .body(new IdentifiantCreeReponse(id.valeur()));
    }

    @PostMapping("/{affectation}/fin")
    public ResponseEntity<Void> terminer(@PathVariable UUID partenaire, @PathVariable("affectation") UUID affectationId,
                                         @RequestBody FinAffectationDemande demande) {
        fin.traiter(new TerminerAffectationCommande(contexte.locataireId(), new PartenaireId(partenaire),
                new AffectationId(affectationId), Optional.ofNullable(demande.date())));
        return ResponseEntity.noContent().build();
    }
}
