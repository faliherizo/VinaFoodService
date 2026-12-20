package ca.vinaitsolution.vinafoodservice.integration.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ChampOData;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CollectionOData;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EnvoiSecret;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.NomOData;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Profil OData du connecteur comptable SAP BTP (VF-47, ADR 0175 ; hypothèse de travail, Q-06 ouverte) : donnée du tenant, versionnée
 * (ADR 0040), qui nomme les collections, les champs logiques, le champ du filtre incrémental et l'envoi du secret au point de jeton.
 * Version 0 : jamais enregistré, le profil par défaut (H1 à H6 de VF-27) s'applique.
 */
public record ProfilOData(LocataireId locataire, Contenu contenu, Revision revision) {

    public static final String CHAMP_EN_DOUBLE = "integration.profil.champ-en-double";

    /**
     * Noms distants complets : chaque collection et chaque champ logique en a un ; deux champs d'une même collection ne partagent pas
     * leur nom. Toutes les erreurs sont rendues ensemble, sur le champ en double ({@code champs.<CHAMP>}).
     */
    public record Contenu(Map<CollectionOData, NomOData> collections, Map<ChampOData, NomOData> champs, NomOData filtreIncremental,
                          EnvoiSecret envoiSecret) {

        public static final Contenu PAR_DEFAUT = new Contenu(defauts(CollectionOData.values(), CollectionOData::parDefaut),
                defauts(ChampOData.values(), ChampOData::parDefaut), new NomOData("LastChangeDateTime"), EnvoiSecret.BASIC);

        public Contenu {
            collections = complet(collections, CollectionOData.class, "collections");
            champs = complet(champs, ChampOData.class, "champs");
            Objects.requireNonNull(filtreIncremental, "filtreIncremental");
            Objects.requireNonNull(envoiSecret, "envoiSecret");
            List<ErreurChamp> doubles = doubles(champs);
            if (!doubles.isEmpty()) {
                throw new ValidationEchouee(doubles);
            }
        }

        public NomOData collection(CollectionOData collection) {
            return collections.get(collection);
        }

        public NomOData champ(ChampOData champ) {
            return champs.get(champ);
        }

        private static <K extends Enum<K>> Map<K, NomOData> complet(Map<K, NomOData> noms, Class<K> type, String prefixe) {
            Objects.requireNonNull(noms, prefixe);
            List<ErreurChamp> absents = Arrays.stream(type.getEnumConstants()).filter(cle -> noms.get(cle) == null)
                    .map(cle -> new ErreurChamp(prefixe + "." + cle.name(), NomOData.INVALIDE)).toList();
            if (!absents.isEmpty()) {
                throw new ValidationEchouee(absents);
            }
            return Collections.unmodifiableMap(new EnumMap<>(noms));
        }

        private static List<ErreurChamp> doubles(Map<ChampOData, NomOData> champs) {
            Set<ChampOData> enDouble = new HashSet<>();
            for (CollectionOData collection : CollectionOData.values()) {
                Set<NomOData> vus = new HashSet<>();
                Arrays.stream(ChampOData.values()).filter(champ -> champ.figureDans(collection))
                        .filter(champ -> !vus.add(champs.get(champ))).forEach(enDouble::add);
            }
            List<ErreurChamp> erreurs = new ArrayList<>();
            Arrays.stream(ChampOData.values()).filter(enDouble::contains)
                    .forEach(champ -> erreurs.add(new ErreurChamp("champs." + champ.name(), CHAMP_EN_DOUBLE)));
            return erreurs;
        }

        private static <K extends Enum<K>> Map<K, NomOData> defauts(K[] cles, Function<K, NomOData> parDefaut) {
            return Arrays.stream(cles).collect(Collectors.toMap(Function.identity(), parDefaut));
        }
    }

    public ProfilOData {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(contenu, "contenu");
        Objects.requireNonNull(revision, "revision");
    }

    /** Profil par défaut du tenant, jamais enregistré (version 0). */
    public static ProfilOData parDefaut(LocataireId locataire) {
        return new ProfilOData(locataire, Contenu.PAR_DEFAUT, new Revision(VersionAgregat.INITIALE, Optional.empty(), Instant.EPOCH));
    }

    /**
     * Remplace le profil sur la version lue.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente si la version lue n'est plus la courante
     */
    public ProfilOData remplacer(Contenu nouveau, Modification modification) {
        return new ProfilOData(locataire, nouveau, revision.succeder(modification));
    }
}
