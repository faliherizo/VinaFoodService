package ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.RemplacerProfilODataCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PorteeEchanges;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ProfilOData;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ProfilODataRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ChampOData;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CollectionOData;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EnvoiSecret;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.NomOData;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.PermissionIntegration;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/**
 * Remplace le profil OData du connecteur comptable (VF-47, ADR 0175) : fonction administrative sur tout le tenant (403 sinon), sur la
 * version lue (ADR 0040). Chaque nom est un identifiant OData simple ; un code inconnu, un nom manquant ou en double est refusé, toutes
 * les erreurs ensemble. Consigné au journal de configuration.
 */
public class RemplacerProfilODataGestionnaire {

    static final String CODE_INCONNU = "integration.profil.code-inconnu";
    static final String ENVOI_INVALIDE = "integration.profil.envoi-invalide";

    private final ProfilODataRepository profils;
    private final PorteeEchanges portee;
    private final Horloge horloge;

    public RemplacerProfilODataGestionnaire(ProfilODataRepository profils, PorteeEchanges portee, Horloge horloge) {
        this.profils = profils;
        this.portee = portee;
        this.horloge = horloge;
    }

    @ModificationConfiguration(domaine = "integration.connecteur-financier.profil")
    public VersionEnregistreeVue traiter(RemplacerProfilODataCommande commande) {
        portee.exigerToutLeTenant(PermissionIntegration.CONNECTER);
        ProfilOData.Contenu contenu = contenu(commande.saisie());
        ProfilOData courant = profils.charger(commande.locataire()).orElseGet(() -> ProfilOData.parDefaut(commande.locataire()));
        ProfilOData remplace = courant.remplacer(contenu, new Modification(commande.versionLue(), commande.auteur(), horloge.maintenant()));
        profils.enregistrer(remplace, commande.versionLue());
        return new VersionEnregistreeVue(remplace.revision().version().numero());
    }

    private static ProfilOData.Contenu contenu(RemplacerProfilODataCommande.Saisie saisie) {
        ErreursValidation erreurs = new ErreursValidation();
        Map<CollectionOData, NomOData> collections = noms(CollectionOData.class, saisie.collections(), "collections", erreurs);
        Map<ChampOData, NomOData> champs = noms(ChampOData.class, saisie.champs(), "champs", erreurs);
        Optional<NomOData> filtre = nom(saisie.filtreIncremental().orElse(null), "filtreIncremental", erreurs);
        Optional<EnvoiSecret> envoi = Arrays.stream(EnvoiSecret.values())
                .filter(valeur -> saisie.envoiSecret().filter(valeur.name()::equals).isPresent()).findFirst();
        if (envoi.isEmpty()) {
            erreurs.ajouter("envoiSecret", ENVOI_INVALIDE);
        }
        erreurs.verifier();
        return new ProfilOData.Contenu(collections, champs, filtre.orElseThrow(), envoi.orElseThrow());
    }

    /** Un nom par code de l'énumération ; un code saisi hors de l'énumération est refusé sur son propre champ. */
    private static <K extends Enum<K>> Map<K, NomOData> noms(Class<K> type, Map<String, String> saisis, String prefixe,
                                                             ErreursValidation erreurs) {
        Map<K, NomOData> noms = new EnumMap<>(type);
        saisis.keySet().stream().filter(code -> Arrays.stream(type.getEnumConstants()).noneMatch(cle -> cle.name().equals(code)))
                .sorted().forEach(code -> erreurs.ajouter(prefixe + "." + code, CODE_INCONNU));
        for (K cle : type.getEnumConstants()) {
            nom(saisis.get(cle.name()), prefixe + "." + cle.name(), erreurs).ifPresent(nom -> noms.put(cle, nom));
        }
        return noms;
    }

    private static Optional<NomOData> nom(String saisi, String champ, ErreursValidation erreurs) {
        try {
            return Optional.of(new NomOData(saisi == null ? null : saisi.strip()));
        } catch (ValidationEchouee invalide) {
            erreurs.ajouter(champ, NomOData.INVALIDE);
            return Optional.empty();
        }
    }
}
