package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.InstallationLecture;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.RepertoireLieuxStockage;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.LieuStockageVue;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Implémente le port publié des lieux de stockage sur la projection de la structure du tenant (référentiel borné à 200). */
@Component
public class RepertoireLieuxStockageAdaptateur implements RepertoireLieuxStockage {

    private final InstallationLecture installations;

    public RepertoireLieuxStockageAdaptateur(InstallationLecture installations) {
        this.installations = installations;
    }

    @Override
    @ReferentielBorne
    public List<LieuStockageVue> lieux(LocataireId locataire, String site) {
        return installation(site).map(id -> installations.lieuxStockage(locataire, id)).orElseGet(List::of);
    }

    /** Un identifiant mal formé ne désigne aucun site (contrat du port) : vide, jamais une exception. */
    private static Optional<InstallationId> installation(String texte) {
        try {
            return Optional.of(new InstallationId(UUID.fromString(texte)));
        } catch (IllegalArgumentException illisible) {
            return Optional.empty();
        }
    }
}
