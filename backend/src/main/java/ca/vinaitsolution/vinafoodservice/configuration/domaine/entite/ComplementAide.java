package ca.vinaitsolution.vinafoodservice.configuration.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.BlocAide;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.CleEcran;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

/**
 * Complément d'aide d'un écran, propre au tenant (MT-11, règle 4) : blocs par langue, fr-CA requis, en-CA facultatif, au plus
 * {@value #BLOCS_MAXIMAUX} blocs par langue. Il s'ajoute au contenu de l'éditeur, sans le remplacer. Toute erreur désigne son bloc.
 */
public record ComplementAide(LocataireId locataire, CleEcran cle, Map<String, List<BlocAide>> blocs) {

    public static final String REFERENCE = "fr-CA";
    public static final Set<String> LANGUES = Set.of("fr-CA", "en-CA");
    public static final int BLOCS_MAXIMAUX = 20;
    public static final String FRANCAIS_REQUIS = "configuration.aide.francais-requis";
    public static final String LANGUE_INCONNUE = "configuration.aide.langue-inconnue";
    public static final String TROP_DE_BLOCS = "configuration.aide.trop-de-blocs";
    public static final String TEXTE_INVALIDE = "configuration.aide.texte-invalide";
    public static final String LIBELLE_INVALIDE = "configuration.aide.libelle-invalide";
    public static final String LIEN_INVALIDE = "configuration.aide.lien-invalide";

    public ComplementAide {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(cle, "cle");
        Objects.requireNonNull(blocs, "blocs");
        List<ErreurChamp> erreurs = erreurs(blocs);
        if (!erreurs.isEmpty()) {
            throw new ValidationEchouee(erreurs);
        }
        Map<String, List<BlocAide>> copie = new TreeMap<>();
        blocs.forEach((langue, liste) -> copie.put(langue, List.copyOf(liste)));
        blocs = Map.copyOf(copie);
    }

    private static List<ErreurChamp> erreurs(Map<String, List<BlocAide>> blocs) {
        List<ErreurChamp> erreurs = new ArrayList<>();
        if (blocs.getOrDefault(REFERENCE, List.of()).isEmpty()) {
            erreurs.add(new ErreurChamp("blocs." + REFERENCE, FRANCAIS_REQUIS));
        }
        new TreeMap<>(blocs).forEach((langue, liste) -> erreurs.addAll(erreursDeLangue(langue, liste)));
        return erreurs;
    }

    private static List<ErreurChamp> erreursDeLangue(String langue, List<BlocAide> liste) {
        String champ = "blocs." + langue;
        if (!LANGUES.contains(langue)) {
            return List.of(new ErreurChamp(champ, LANGUE_INCONNUE));
        }
        if (liste.size() > BLOCS_MAXIMAUX) {
            return List.of(new ErreurChamp(champ, TROP_DE_BLOCS));
        }
        List<ErreurChamp> erreurs = new ArrayList<>();
        for (int rang = 0; rang < liste.size(); rang++) {
            erreurs.addAll(erreursDuBloc(champ + "[" + rang + "]", liste.get(rang)));
        }
        return erreurs;
    }

    private static List<ErreurChamp> erreursDuBloc(String champ, BlocAide bloc) {
        return switch (bloc) {
            case BlocAide.Paragraphe paragraphe -> paragraphe.estValide() ? List.of() : List.of(new ErreurChamp(champ + ".texte", TEXTE_INVALIDE));
            case BlocAide.Lien lien -> {
                List<ErreurChamp> erreurs = new ArrayList<>();
                if (!lien.aUnLibelleValide()) {
                    erreurs.add(new ErreurChamp(champ + ".libelle", LIBELLE_INVALIDE));
                }
                if (!lien.aUneAdresseSure()) {
                    erreurs.add(new ErreurChamp(champ + ".adresse", LIEN_INVALIDE));
                }
                yield erreurs;
            }
        };
    }
}
