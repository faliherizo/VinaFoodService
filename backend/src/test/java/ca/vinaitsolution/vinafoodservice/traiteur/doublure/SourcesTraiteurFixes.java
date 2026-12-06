package ca.vinaitsolution.vinafoodservice.traiteur.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.CoutsTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.DenreesTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.MetsTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.ReferencesTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.SitesTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.CoutPortionTraiteurVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.DenreeTraiteurVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.MetsTraiteurVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.ReferenceTraiteurVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.SiteTraiteurVue;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.SiteId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Modules voisins vus par le traiteur, fixés par le test : sites, référentiels, mets, denrées et coûts d'un tenant. */
public class SourcesTraiteurFixes implements SitesTraiteur, ReferencesTraiteur, CoutsTraiteur {

    public static final ZoneId FUSEAU = ZoneId.of("America/Montreal");

    private final Map<UUID, SiteTraiteurVue> sites = new LinkedHashMap<>();
    private final Map<String, List<ReferenceTraiteurVue>> references = new HashMap<>();
    private final Map<UUID, MetsTraiteurVue> mets = new LinkedHashMap<>();
    private final Map<UUID, DenreeTraiteurVue> denrees = new LinkedHashMap<>();
    private final Map<UUID, CoutPortionTraiteurVue> couts = new HashMap<>();
    public final List<Set<UUID>> recettesChiffrees = new ArrayList<>();

    public SiteId ouvrir(String nom) {
        return inscrire(nom, true);
    }

    public SiteId fermer(String nom) {
        return inscrire(nom, false);
    }

    private SiteId inscrire(String nom, boolean estOuvert) {
        UUID id = UUID.randomUUID();
        sites.put(id, new SiteTraiteurVue(id, nom, FUSEAU, estOuvert));
        return new SiteId(id);
    }

    /** Désigne le rôle (même vide) et y ajoute une valeur, en vigueur ou retirée. */
    public UUID designer(String role, String code, boolean estEnVigueur) {
        UUID id = UUID.randomUUID();
        references.computeIfAbsent(role, cle -> new ArrayList<>())
                .add(new ReferenceTraiteurVue(id, code, Map.of("fr", code, "en", code), estEnVigueur));
        return id;
    }

    public UUID inscrireMets(String nom) {
        UUID id = UUID.randomUUID();
        mets.put(id, new MetsTraiteurVue(id, nom));
        return id;
    }

    public DenreeTraiteurVue inscrireDenree(String nom, boolean estActive) {
        DenreeTraiteurVue denree = new DenreeTraiteurVue(UUID.randomUUID(), nom, estActive, UUID.randomUUID());
        denrees.put(denree.id(), denree);
        return denree;
    }

    public void couter(UUID recette, String coutParPortion, boolean estPartiel) {
        couts.put(recette, new CoutPortionTraiteurVue(new BigDecimal(coutParPortion), estPartiel));
    }

    @Override
    public Optional<SiteTraiteurVue> site(LocataireId locataire, SiteId site) {
        return Optional.ofNullable(sites.get(site.valeur()));
    }

    @Override
    public List<SiteTraiteurVue> sites(LocataireId locataire) {
        return List.copyOf(sites.values());
    }

    @Override
    public Optional<List<ReferenceTraiteurVue>> valeurs(LocataireId locataire, String role) {
        return Optional.ofNullable(references.get(role)).map(List::copyOf);
    }

    @Override
    public Map<UUID, CoutPortionTraiteurVue> coutsParPortion(LocataireId locataire, SiteId site, LocalDate jour, Set<UUID> recettes) {
        recettesChiffrees.add(Set.copyOf(recettes));
        Map<UUID, CoutPortionTraiteurVue> trouves = new HashMap<>(couts);
        trouves.keySet().retainAll(recettes);
        return trouves;
    }

    /** Mets du bottin vus par le traiteur. */
    public MetsTraiteur mets() {
        return new MetsTraiteur() {
            @Override
            public Page<MetsTraiteurVue> actifs(LocataireId locataire, Pagination pagination) {
                List<MetsTraiteurVue> tous = List.copyOf(mets.values());
                return new Page<>(tous, pagination.page(), pagination.taille(), tous.size());
            }

            @Override
            public Map<UUID, MetsTraiteurVue> parIdentifiants(LocataireId locataire, Set<UUID> recettes) {
                Map<UUID, MetsTraiteurVue> trouves = new HashMap<>(mets);
                trouves.keySet().retainAll(recettes);
                return trouves;
            }
        };
    }

    /** Denrées du catalogue vues par le traiteur. */
    public DenreesTraiteur denrees() {
        return new DenreesTraiteur() {
            @Override
            public List<DenreeTraiteurVue> rechercher(LocataireId locataire, String texte) {
                return denrees.values().stream().filter(DenreeTraiteurVue::estActive).filter(denree -> denree.nom().contains(texte))
                        .toList();
            }

            @Override
            public Map<UUID, DenreeTraiteurVue> parIdentifiants(LocataireId locataire, Set<UUID> identifiants) {
                Map<UUID, DenreeTraiteurVue> trouves = new HashMap<>(denrees);
                trouves.keySet().retainAll(identifiants);
                return trouves;
            }
        };
    }
}
