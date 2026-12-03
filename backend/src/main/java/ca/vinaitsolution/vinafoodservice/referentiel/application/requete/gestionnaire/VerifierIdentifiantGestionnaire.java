package ca.vinaitsolution.vinafoodservice.referentiel.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.referentiel.application.port.TypeIdentifiantLecture;
import ca.vinaitsolution.vinafoodservice.referentiel.application.requete.VerifierIdentifiantRequete;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.IdentifiantVerifieVue;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.TypeIdentifiantVue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.politique.PolitiquesValidationIdentifiant;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.ValeurSaisie;

import java.util.Optional;

/** Vérifie une valeur selon la politique du type actif ; type inconnu ou inactif → vide (le demandeur répond « invalide »). */
public class VerifierIdentifiantGestionnaire {

    private final TypeIdentifiantLecture types;
    private final PolitiquesValidationIdentifiant politiques;

    public VerifierIdentifiantGestionnaire(TypeIdentifiantLecture types, PolitiquesValidationIdentifiant politiques) {
        this.types = types;
        this.politiques = politiques;
    }

    public Optional<IdentifiantVerifieVue> traiter(VerifierIdentifiantRequete requete) {
        return types.parCode(requete.locataire(), requete.codeType())
                .filter(TypeIdentifiantVue::estActif)
                .map(type -> verifier(type, requete.valeurSaisie()));
    }

    private IdentifiantVerifieVue verifier(TypeIdentifiantVue type, String valeurSaisie) {
        Optional<String> normalisee = ValeurSaisie.depuis(valeurSaisie).map(ValeurSaisie::normalisee);
        boolean estValide = normalisee.flatMap(valeur -> politiques.parCode(type.algorithmeValidation())
                        .map(politique -> politique.estValide(valeur, type.parametreValidation())))
                .orElse(false);
        return new IdentifiantVerifieVue(type, estValide, normalisee.orElse(""));
    }
}
