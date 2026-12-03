package ca.vinaitsolution.vinafoodservice.configuration.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.configuration.api.dto.BlocAideDemande;
import ca.vinaitsolution.vinafoodservice.configuration.api.dto.ComplementAideDemande;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.DefinirComplementAideCommande;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.RetirerComplementAideCommande;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.gestionnaire.DefinirComplementAideGestionnaire;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.gestionnaire.RetirerComplementAideGestionnaire;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/** Définition et retrait des compléments d'aide (MT-11, règles 4 à 6), réservés à l'administration, journalisés. */
@RestController
@RequestMapping(ComplementAideController.CHEMIN)
public class EditionComplementAideController {

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final DefinirComplementAideGestionnaire definition;
    private final RetirerComplementAideGestionnaire retrait;

    public EditionComplementAideController(ContexteLocataire contexte, ContexteUtilisateur utilisateur,
                                           DefinirComplementAideGestionnaire definition, RetirerComplementAideGestionnaire retrait) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.definition = definition;
        this.retrait = retrait;
    }

    /** Un bloc nul ou un champ absent est transmis tel quel : le gestionnaire le refuse sur son champ. */
    @PostMapping("/{cle}")
    public ResponseEntity<Void> definir(@PathVariable String cle, @RequestBody ComplementAideDemande demande) {
        Map<String, List<DefinirComplementAideCommande.SaisieBloc>> blocs = Objects.requireNonNullElse(demande.blocs(),
                Map.<String, List<BlocAideDemande>>of()).entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey,
                entree -> Objects.requireNonNullElse(entree.getValue(), List.<BlocAideDemande>of()).stream()
                        .map(EditionComplementAideController::saisie).toList()));
        definition.traiter(new DefinirComplementAideCommande(contexte.locataireId(), cle, blocs, utilisateur.acteur()));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{cle}/retrait")
    public ResponseEntity<Void> retirer(@PathVariable String cle) {
        retrait.traiter(new RetirerComplementAideCommande(contexte.locataireId(), cle, utilisateur.acteur()));
        return ResponseEntity.noContent().build();
    }

    private static DefinirComplementAideCommande.SaisieBloc saisie(BlocAideDemande bloc) {
        BlocAideDemande lu = Objects.requireNonNullElse(bloc, new BlocAideDemande(null, null, null, null));
        return new DefinirComplementAideCommande.SaisieBloc(Optional.ofNullable(lu.type()), Optional.ofNullable(lu.texte()),
                Optional.ofNullable(lu.libelle()), Optional.ofNullable(lu.adresse()));
    }
}
