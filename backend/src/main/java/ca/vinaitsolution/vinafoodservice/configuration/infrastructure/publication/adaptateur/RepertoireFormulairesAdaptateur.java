package ca.vinaitsolution.vinafoodservice.configuration.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.configuration.application.mappeur.FormulaireVueMappeur;
import ca.vinaitsolution.vinafoodservice.configuration.application.port.RepertoireFormulaires;
import ca.vinaitsolution.vinafoodservice.configuration.application.vue.FormulairePublieVue;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.entite.Formulaire;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.port.FormulaireRepository;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.FormulaireId;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Versions publiées des formulaires, publiées au module des événements (MT-06 b). Identifiant mal formé : formulaire inconnu. */
@Component
public class RepertoireFormulairesAdaptateur implements RepertoireFormulaires {

    private final FormulaireRepository formulaires;

    public RepertoireFormulairesAdaptateur(FormulaireRepository formulaires) {
        this.formulaires = formulaires;
    }

    @Override
    public Optional<FormulairePublieVue> publie(LocataireId locataire, String formulaireId) {
        return charger(locataire, formulaireId).flatMap(formulaire -> formulaire.versionPubliee()
                .map(version -> FormulaireVueMappeur.publie(formulaire, version)));
    }

    @Override
    public Optional<FormulairePublieVue> version(LocataireId locataire, String formulaireId, int version) {
        return charger(locataire, formulaireId).flatMap(formulaire -> formulaire.version(version).filter(lue -> lue.estPubliee())
                .map(lue -> FormulaireVueMappeur.publie(formulaire, lue)));
    }

    @Override
    @ReferentielBorne
    public List<FormulairePublieVue> publies(LocataireId locataire) {
        return formulaires.lister(locataire).stream().flatMap(formulaire -> formulaire.versionPubliee()
                .map(version -> FormulaireVueMappeur.publie(formulaire, version)).stream()).toList();
    }

    private Optional<Formulaire> charger(LocataireId locataire, String formulaireId) {
        return identifiant(formulaireId).flatMap(id -> formulaires.charger(locataire, new FormulaireId(id)));
    }

    private static Optional<UUID> identifiant(String texte) {
        try {
            return Optional.of(UUID.fromString(texte));
        } catch (IllegalArgumentException malForme) {
            return Optional.empty();
        }
    }
}
