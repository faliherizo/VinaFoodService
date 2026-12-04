package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.PartenaireLecture;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.RepertoirePartenaires;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.PartenaireVue;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PartenaireId;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Implémente le port publié des partenaires ; « en cours » s'évalue au jour de l'horloge de la plateforme. */
@Component
public class RepertoirePartenairesAdaptateur implements RepertoirePartenaires {

    private final PartenaireLecture partenaires;
    private final Horloge horloge;

    public RepertoirePartenairesAdaptateur(PartenaireLecture partenaires, Horloge horloge) {
        this.partenaires = partenaires;
        this.horloge = horloge;
    }

    @Override
    public Optional<PartenaireVue> partenaire(LocataireId locataire, String partenaireId) {
        return identifiant(partenaireId).flatMap(id -> partenaires.partenaire(locataire, id));
    }

    @Override
    @ReferentielBorne
    public Set<UUID> sitesDesservis(LocataireId locataire, String partenaireId) {
        return identifiant(partenaireId).map(id -> partenaires.sitesDesservis(locataire, id, horloge.aujourdhui())).orElse(Set.of());
    }

    /** Un identifiant mal formé ne désigne aucun partenaire (contrat du port) : vide, jamais une exception. */
    private static Optional<PartenaireId> identifiant(String texte) {
        try {
            return Optional.of(new PartenaireId(UUID.fromString(texte)));
        } catch (IllegalArgumentException illisible) {
            return Optional.empty();
        }
    }
}
