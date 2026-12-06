package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.PrevisionsPubliees;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.TypesPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.PrevoirPresencesRequete;
import ca.vinaitsolution.vinafoodservice.prevision.application.service.PrevisionSite;
import ca.vinaitsolution.vinafoodservice.prevision.application.service.SourcesPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PresencesPublieesVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PrevisionPresencesVue;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.politique.PolitiquesPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Implémente le port publié : la prévision de l'écran des présences (VF-16), sans la portée de l'utilisateur, réduite à sa valeur. */
@Component
public class PrevisionsPublieesAdaptateur implements PrevisionsPubliees {

    private static final String AUCUNE = "";

    private final PrevisionSite prevision;

    public PrevisionsPublieesAdaptateur(SourcesPrevision sources, TypesPrevision types, PolitiquesPrevision strategies, Horloge horloge) {
        this.prevision = new PrevisionSite(sources, types, strategies, horloge);
    }

    @Override
    public PresencesPublieesVue presencesPrevues(LocataireId locataire, String site, LocalDate du, LocalDate au) {
        Optional<SiteId> identifiant = site(site);
        if (identifiant.isEmpty() || au.isBefore(du) || ChronoUnit.DAYS.between(du, au) >= JOURS_MAXIMUM) {
            return new PresencesPublieesVue(AUCUNE, false, List.of());
        }
        PrevisionPresencesVue prevue = prevision.prevoir(new PrevoirPresencesRequete(locataire, identifiant.get(), du, au));
        return new PresencesPublieesVue(prevue.strategie(), prevue.typesRepasDesignes(), prevue.lignes().stream()
                .map(ligne -> new PresencesPublieesVue.Repas(ligne.jour(), ligne.typeRepasId(), ligne.prevision().valeur())).toList());
    }

    /** Un identifiant absent ou mal formé ne désigne aucun site (contrat du port) : vide, jamais une exception. */
    private static Optional<SiteId> site(String texte) {
        if (texte == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(new SiteId(UUID.fromString(texte)));
        } catch (IllegalArgumentException illisible) {
            return Optional.empty();
        }
    }
}
