package ca.vinaitsolution.vinafoodservice.recette.domaine.entite;

import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ContenuVersion;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.EtatVersion;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.JalonsVersion;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Version numérotée d'une recette (ADR 0113) : son état, son contenu et ses instants. Immuable ; seule une version
 * {@code BROUILLON} reçoit un nouveau contenu, une version {@code ACTIVE} devient {@code REMPLACEE} et ne change plus.
 */
public record VersionRecette(int numero, EtatVersion etat, ContenuVersion contenu, JalonsVersion jalons) {

    public VersionRecette {
        Objects.requireNonNull(etat, "etat");
        Objects.requireNonNull(contenu, "contenu");
        Objects.requireNonNull(jalons, "jalons");
        if (numero < 1 || numero > Recette.VERSIONS_MAX) {
            throw new IllegalArgumentException("Numéro de version hors bornes");
        }
    }

    static VersionRecette brouillon(int numero, ContenuVersion contenu, Instant le) {
        return new VersionRecette(numero, EtatVersion.BROUILLON, contenu, JalonsVersion.creeeLe(le));
    }

    public boolean estBrouillon() {
        return etat == EtatVersion.BROUILLON;
    }

    public boolean estActive() {
        return etat == EtatVersion.ACTIVE;
    }

    VersionRecette avecContenu(ContenuVersion nouveau) {
        exiger(EtatVersion.BROUILLON);
        return new VersionRecette(numero, etat, nouveau, jalons);
    }

    VersionRecette activee(Instant le) {
        exiger(EtatVersion.BROUILLON);
        return new VersionRecette(numero, EtatVersion.ACTIVE, contenu,
                new JalonsVersion(jalons.creeeLe(), Optional.of(le), Optional.empty()));
    }

    VersionRecette remplacee(Instant le) {
        exiger(EtatVersion.ACTIVE);
        return new VersionRecette(numero, EtatVersion.REMPLACEE, contenu,
                new JalonsVersion(jalons.creeeLe(), jalons.activeeLe(), Optional.of(le)));
    }

    private void exiger(EtatVersion attendu) {
        if (etat != attendu) {
            throw new IllegalStateException("Version " + numero + " à l'état " + etat + ", " + attendu + " attendu");
        }
    }
}
