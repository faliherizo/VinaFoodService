package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.ClassementsPertesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.FamillesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.FournisseursPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.TypesRepasPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.ExplicationVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.LigneRapportVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.SitePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AxeConsolidation;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Contribution;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.LigneRapport;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Produit un rapport entier (EF-13 à EF-16) : portée, faits, consolidation sur l'axe, total, écart de chaque ligne au coût par
 * portion du total (EF-15) et facteurs publiés (ADR 0104). Les libellés de l'axe ne sont lus que s'il en a besoin.
 */
public record AssemblageRapport(PorteePilotage portee, CalculRapport calcul, Sources sources, Horloge horloge) {

    public static final String AXE_HORS_PORTEE = "pilotage.rapport.axe-hors-portee";

    /**
     * Libellés des types de repas ; noms des fournisseurs et libellés des familles d'aliments (VF-51) ; libellés des causes et des
     * catégories de pertes (VF-98). Les noms des prestataires viennent du découpage des faits (ADR 0207).
     */
    public record Sources(TypesRepasPilotage typesRepas, FournisseursPilotage fournisseurs, FamillesPilotage familles,
                          ClassementsPertesPilotage classements) {

        public Sources {
            Objects.requireNonNull(classements, "classements");
            Objects.requireNonNull(typesRepas, "typesRepas");
            Objects.requireNonNull(fournisseurs, "fournisseurs");
            Objects.requireNonNull(familles, "familles");
        }
    }

    public AssemblageRapport {
        Objects.requireNonNull(portee, "portee");
        Objects.requireNonNull(calcul, "calcul");
        Objects.requireNonNull(sources, "sources");
        Objects.requireNonNull(horloge, "horloge");
    }

    public RapportProduit produire(LocataireId locataire, ParametresRapport parametres, String langue) {
        Set<String> lectures = LecturesRapport.supplementaires(parametres.rapport());
        if (parametres.axe().exigeLeTenantEntier() && !portee.organisationEntiere(lectures)) {
            throw ValidationEchouee.surLeChamp("axe", AXE_HORS_PORTEE);
        }
        List<SitePilotageVue> sites = portee.perimetre(locataire, parametres.site(), lectures);
        CalculRapport.Jours jours = CalculRapport.Jours.de(parametres, horloge.aujourdhui());
        CalculRapport.Faits expliques = calcul.expliques(locataire, parametres, identifiants(sites), horloge.aujourdhui());
        List<FaitRapport> faits = expliques.faits();
        AxeConsolidation axe = parametres.axe();
        Consolidation.Libelles libelles = new Consolidation.Libelles(noms(sites), expliques.prestataires(),
                typesRepas(locataire, axe, langue), achats(locataire, axe, langue), pertes(locataire, axe, langue));
        Map<CleLigne, Contribution> lignes = new Consolidation(axe, libelles).consolider(faits);
        LigneRapport total = ligne(faits.stream().map(FaitRapport::contribution).reduce(Contribution.NULLE, Contribution::plus),
                parametres);
        return new RapportProduit(parametres, new LigneRapportVue(CleLigne.AUCUNE.id(), CleLigne.AUCUNE.libelle(), total,
                Optional.empty()), lignes.entrySet().stream().map(entree -> vue(entree, parametres, total)).toList(),
                explication(jours, lignes, expliques));
    }

    private static Map<UUID, String> noms(List<SitePilotageVue> sites) {
        return sites.stream().collect(Collectors.toMap(SitePilotageVue::id, SitePilotageVue::nom));
    }

    private Map<UUID, String> typesRepas(LocataireId locataire, AxeConsolidation axe, String langue) {
        return axe == AxeConsolidation.MENU ? sources.typesRepas().libelles(locataire, langue) : Map.of();
    }

    private Consolidation.Achats achats(LocataireId locataire, AxeConsolidation axe, String langue) {
        Map<UUID, String> fournisseurs = axe == AxeConsolidation.FOURNISSEUR ? sources.fournisseurs().noms(locataire) : Map.of();
        Map<UUID, String> familles = axe == AxeConsolidation.FAMILLE ? sources.familles().libelles(locataire, langue) : Map.of();
        return new Consolidation.Achats(fournisseurs, familles);
    }

    private Consolidation.Pertes pertes(LocataireId locataire, AxeConsolidation axe, String langue) {
        Map<UUID, String> causes = axe == AxeConsolidation.CAUSE ? sources.classements().causes(locataire, langue) : Map.of();
        Map<UUID, String> categories = axe == AxeConsolidation.CATEGORIE ? sources.classements().categories(locataire, langue)
                : Map.of();
        return new Consolidation.Pertes(causes, categories);
    }

    private static LigneRapportVue vue(Map.Entry<CleLigne, Contribution> entree, ParametresRapport parametres, LigneRapport total) {
        LigneRapport ligne = ligne(entree.getValue(), parametres);
        return new LigneRapportVue(entree.getKey().id(), entree.getKey().libelle(), ligne, ligne.ecartAuCoutUnitaire(total));
    }

    private static LigneRapport ligne(Contribution cumul, ParametresRapport parametres) {
        return LigneRapport.de(cumul, parametres.estUneComparaison(), parametres.rapport().estAttribuable());
    }

    private static ExplicationVue explication(CalculRapport.Jours jours, Map<CleLigne, Contribution> lignes, CalculRapport.Faits faits) {
        Contribution.Lacunes lacunes = lignes.values().stream().map(Contribution::lacunes)
                .reduce(Contribution.Lacunes.AUCUNE, Contribution.Lacunes::plus);
        return new ExplicationVue(ExplicationVue.SEQUENTIELLE, jours.a(), jours.b(),
                new ExplicationVue.Lacunes(lacunes.metsNonChiffres(), lacunes.pertesNonValorisees(), faits.repasExclus(),
                        faits.joursEstimes()), faits.tranches());
    }

    private static Set<UUID> identifiants(List<SitePilotageVue> sites) {
        return sites.stream().map(SitePilotageVue::id).collect(Collectors.toSet());
    }
}
