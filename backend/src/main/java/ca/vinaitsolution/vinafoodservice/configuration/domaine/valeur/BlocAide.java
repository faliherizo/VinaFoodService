package ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur;

import java.util.Objects;

/**
 * Bloc d'un complément d'aide (MT-11, règle 4, H-3) : paragraphe de texte ou lien ; jamais de HTML. Un lien vise une adresse
 * {@code https://} ou un chemin interne de l'application.
 */
public sealed interface BlocAide permits BlocAide.Paragraphe, BlocAide.Lien {

    int TEXTE_MAXIMAL = 2000;
    int LIBELLE_MAXIMAL = 120;
    /** Noms de type d'un bloc, communs à la saisie, à la vue et au stockage. */
    String PARAGRAPHE = "PARAGRAPHE";
    String LIEN = "LIEN";

    String type();

    /** Paragraphe de texte brut. */
    record Paragraphe(String texte) implements BlocAide {

        public Paragraphe {
            Objects.requireNonNull(texte, "texte");
        }

        @Override
        public String type() {
            return PARAGRAPHE;
        }

        public boolean estValide() {
            return !texte.isBlank() && texte.length() <= TEXTE_MAXIMAL;
        }
    }

    /** Lien : libellé affiché et adresse sûre. */
    record Lien(String libelle, String adresse) implements BlocAide {

        public Lien {
            Objects.requireNonNull(libelle, "libelle");
            Objects.requireNonNull(adresse, "adresse");
        }

        @Override
        public String type() {
            return LIEN;
        }

        public boolean aUnLibelleValide() {
            return !libelle.isBlank() && libelle.length() <= LIBELLE_MAXIMAL;
        }

        /**
         * Seuls {@code https://hôte…} et un chemin interne {@code /…} sont admis ; ni {@code //} ni barre oblique inverse, que le
         * navigateur lit comme {@code /} (norme WHATWG URL) : {@code /\hote} changerait d'hôte.
         */
        public boolean aUneAdresseSure() {
            return adresse.matches("https://[^\\s/\\\\]+(/[^\\s\\\\]*)?") || adresse.matches("/(?![/\\\\])[^\\s\\\\]*");
        }
    }
}
