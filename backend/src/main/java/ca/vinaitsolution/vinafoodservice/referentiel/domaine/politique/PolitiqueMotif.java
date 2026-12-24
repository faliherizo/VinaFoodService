package ca.vinaitsolution.vinafoodservice.referentiel.domaine.politique;

import java.util.Optional;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * {@code MOTIF} : la valeur normalisée doit correspondre entièrement à une expression régulière fournie par le tenant
 * (ex. matricule d'employé : {@code [A-Z]{4}\d{8}}). Le motif est borné en longueur et la valeur l'est aussi
 * (64 caractères), ce qui borne le coût d'évaluation ; les constructions de rétroréférence, sources de retour arrière
 * catastrophique, sont refusées.
 */
public final class PolitiqueMotif implements PolitiqueValidationIdentifiant {

    public static final String CODE = "MOTIF";
    static final int LONGUEUR_MAXIMALE = 120;
    private static final Pattern RETROREFERENCE = Pattern.compile("\\\\[1-9k]");

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public boolean accepteParametre(Optional<String> parametre) {
        return parametre.filter(motif -> motif.length() <= LONGUEUR_MAXIMALE)
                .filter(motif -> !RETROREFERENCE.matcher(motif).find())
                .filter(PolitiqueMotif::compile)
                .isPresent();
    }

    @Override
    public boolean estValide(String valeurNormalisee, Optional<String> parametre) {
        return parametre.filter(this::estAccepte)
                .map(motif -> Pattern.compile(motif).matcher(valeurNormalisee).matches())
                .orElse(false);
    }

    private boolean estAccepte(String motif) {
        return accepteParametre(Optional.of(motif));
    }

    private static boolean compile(String motif) {
        try {
            Pattern.compile(motif);
            return true;
        } catch (PatternSyntaxException exception) {
            return false;
        }
    }
}
