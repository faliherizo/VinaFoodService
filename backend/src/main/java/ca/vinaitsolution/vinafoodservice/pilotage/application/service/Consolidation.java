package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.PerteObjetVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AxeConsolidation;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Contribution;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;

/**
 * Consolidation des faits sur un axe (EF-14) : la clé de chaque fait — sa recette, son objet perdu ou sa denrée achetée, son repas, son
 * site, le prestataire en vigueur à sa date (VF-98, ADR 0207), le fournisseur ou la famille d'aliments d'un achat, la cause ou la
 * catégorie d'une perte (EF-50), ou l'organisation — et la somme exacte des contributions par clé.
 */
public record Consolidation(AxeConsolidation axe, Libelles libelles) {

    /**
     * Noms des sites, noms des prestataires (par prestataire) et libellés des types de repas lus pour cet axe ; noms des fournisseurs
     * et libellés des familles d'aliments des achats ; libellés des causes et des catégories de pertes.
     */
    public record Libelles(Map<UUID, String> sites, Map<UUID, String> prestataires, Map<UUID, String> typesRepas, Achats achats,
                           Pertes pertes) {

        public Libelles {
            sites = Map.copyOf(sites);
            prestataires = Map.copyOf(prestataires);
            typesRepas = Map.copyOf(typesRepas);
            Objects.requireNonNull(achats, "achats");
            Objects.requireNonNull(pertes, "pertes");
        }

        public Libelles(Map<UUID, String> sites, Map<UUID, String> prestataires, Map<UUID, String> typesRepas, Achats achats) {
            this(sites, prestataires, typesRepas, achats, Pertes.AUCUNE);
        }

        public Libelles(Map<UUID, String> sites, Map<UUID, String> prestataires, Map<UUID, String> typesRepas) {
            this(sites, prestataires, typesRepas, Achats.AUCUN);
        }
    }

    /** Libellés des causes et des catégories de pertes (lus pour ces seuls axes). */
    public record Pertes(Map<UUID, String> causes, Map<UUID, String> categories) {

        public static final Pertes AUCUNE = new Pertes(Map.of(), Map.of());

        public Pertes {
            causes = Map.copyOf(causes);
            categories = Map.copyOf(categories);
        }
    }

    /** Noms des fournisseurs et libellés des familles d'aliments (lus pour ces seuls axes). */
    public record Achats(Map<UUID, String> fournisseurs, Map<UUID, String> familles) {

        public static final Achats AUCUN = new Achats(Map.of(), Map.of());

        public Achats {
            fournisseurs = Map.copyOf(fournisseurs);
            familles = Map.copyOf(familles);
        }
    }

    public Consolidation {
        Objects.requireNonNull(axe, "axe");
        Objects.requireNonNull(libelles, "libelles");
    }

    /** Lignes triées par libellé puis identifiant (voir {@link CleLigne#ORDRE}). */
    public Map<CleLigne, Contribution> consolider(List<FaitRapport> faits) {
        Map<CleLigne, Contribution> lignes = new TreeMap<>(CleLigne.ORDRE);
        faits.forEach(fait -> lignes.merge(cle(fait), fait.contribution(), Contribution::plus));
        return lignes;
    }

    CleLigne cle(FaitRapport fait) {
        UUID site = fait.origine().siteId();
        return switch (axe) {
            case RECETTE -> CleLigne.de(fait.origine().objetId(), Optional.of(fait.nom()));
            case MENU -> fait.origine().typeRepasId().map(type -> CleLigne.de(type, Optional.ofNullable(libelles.typesRepas().get(type))))
                    .orElse(CleLigne.AUCUNE);
            case SITE -> CleLigne.de(site, Optional.ofNullable(libelles.sites().get(site)));
            case PRESTATAIRE -> fait.origine().prestataireId().map(prestataire -> CleLigne.de(prestataire,
                    Optional.ofNullable(libelles.prestataires().get(prestataire)))).orElse(CleLigne.AUCUNE);
            case ORGANISATION -> CleLigne.AUCUNE;
            case FOURNISSEUR -> fait.origine().achat().map(achat -> CleLigne.de(achat.fournisseurId(),
                    Optional.ofNullable(libelles.achats().fournisseurs().get(achat.fournisseurId())))).orElse(CleLigne.AUCUNE);
            case FAMILLE -> fait.origine().achat().flatMap(FaitRapport.Achat::familleId).map(famille -> CleLigne.de(famille,
                    Optional.ofNullable(libelles.achats().familles().get(famille)))).orElse(CleLigne.AUCUNE);
            case CAUSE -> fait.origine().classement().map(PerteObjetVue.Classement::causeId).map(cause -> CleLigne.de(cause,
                    Optional.ofNullable(libelles.pertes().causes().get(cause)))).orElse(CleLigne.AUCUNE);
            case CATEGORIE -> fait.origine().classement().map(PerteObjetVue.Classement::categorieId).map(categorie -> CleLigne.de(
                    categorie, Optional.ofNullable(libelles.pertes().categories().get(categorie)))).orElse(CleLigne.AUCUNE);
        };
    }
}
