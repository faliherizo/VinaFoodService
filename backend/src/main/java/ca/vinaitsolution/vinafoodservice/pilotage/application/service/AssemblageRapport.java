package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.FamillesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.FournisseursPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.PrestatairesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.TypesRepasPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.ExplicationVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.LigneRapportVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.PrestatairePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.SitePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AxeConsolidation;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Contribution;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.LigneRapport;

import java.time.LocalDate;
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

    /** Prestataires des sites, libellés des types de repas ; noms des fournisseurs et libellés des familles d'aliments (VF-51). */
    public record Sources(PrestatairesPilotage prestataires, TypesRepasPilotage typesRepas, FournisseursPilotage fournisseurs,
                          FamillesPilotage familles) {

        public Sources {
            Objects.requireNonNull(prestataires, "prestataires");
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
        Map<CleLigne, Contribution> lignes = new Consolidation(parametres.axe(), libelles(locataire, parametres, sites, langue))
                .consolider(faits);
        LigneRapport total = ligne(faits.stream().map(FaitRapport::contribution).reduce(Contribution.NULLE, Contribution::plus),
                parametres);
        return new RapportProduit(parametres, new LigneRapportVue(CleLigne.AUCUNE.id(), CleLigne.AUCUNE.libelle(), total,
                Optional.empty()), lignes.entrySet().stream().map(entree -> vue(entree, parametres, total)).toList(),
                explication(jours, lignes, expliques));
    }

    private Consolidation.Libelles libelles(LocataireId locataire, ParametresRapport parametres, List<SitePilotageVue> sites,
                                            String langue) {
        Map<UUID, String> noms = sites.stream().collect(Collectors.toMap(SitePilotageVue::id, SitePilotageVue::nom));
        Map<UUID, PrestatairePilotageVue> prestataires = parametres.axe() == AxeConsolidation.PRESTATAIRE
                ? sources.prestataires().prestataires(locataire, jourAffiche(parametres)).stream()
                .collect(Collectors.toMap(PrestatairePilotageVue::siteId, prestataire -> prestataire, (premier, second) -> premier))
                : Map.of();
        Map<UUID, String> typesRepas = parametres.axe() == AxeConsolidation.MENU ? sources.typesRepas().libelles(locataire, langue)
                : Map.of();
        Map<UUID, String> fournisseurs = parametres.axe() == AxeConsolidation.FOURNISSEUR ? sources.fournisseurs().noms(locataire)
                : Map.of();
        Map<UUID, String> familles = parametres.axe() == AxeConsolidation.FAMILLE ? sources.familles().libelles(locataire, langue)
                : Map.of();
        return new Consolidation.Libelles(noms, prestataires, typesRepas, new Consolidation.Achats(fournisseurs, familles));
    }

    private LocalDate jourAffiche(ParametresRapport parametres) {
        return parametres.b().orElse(parametres.a()).dateReference(horloge.aujourdhui());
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
                        faits.joursEstimes()));
    }

    private static Set<UUID> identifiants(List<SitePilotageVue> sites) {
        return sites.stream().map(SitePilotageVue::id).collect(Collectors.toSet());
    }
}
