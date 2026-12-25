import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { MenuGateway, RetourCycle } from "../../application/port/MenuGateway";
import type {
  Controles, CoutPrevisionnel, GabaritMets, MetsClasse, ModificationMenu, ParametresCout, PopularitesCycle, ReferencesMenu, Regle,
  SaisieRegle, SaisieRepas, Strategie,
} from "../../domaine/modele/Composition";
import type {
  Calage, Cycle, CycleResume, JourCalendrier, JourneeThematique, NouveauCycle, PageListe, Site,
} from "../../domaine/modele/Cycle";
import type { MenuDuJour } from "../../domaine/modele/MenuDuJour";
import type { DecisionAPrendre, DecisionEnregistree, DemandeRecommandations, Recommandations } from "../../domaine/modele/Recommandation";
import type {
  ComparaisonScenarios, DemandeSimulation, NouveauScenario, ScenarioResume, Simulation,
} from "../../domaine/modele/Simulation";
import type { CalageDto, CalendrierDto, JourneeThematiqueDto, SiteDto } from "../dto/CalendrierDto";
import type {
  ControlesDto, CoutPrevisionnelDto, GabaritMetsDto, MetsDto, ModificationMenuDto, PageDto, ParametresCoutDto, PopularitesCycleDto,
  ReferencesMenuDto, RegleDto, StrategieDto,
} from "../dto/CompositionDto";
import type { CycleDto, IdentifiantCreeDto, PageCyclesDto } from "../dto/CycleDto";
import type { MenuDuJourDto } from "../dto/MenuDuJourDto";
import type { DecisionCreeeDto, DecisionDto, RecommandationsDto } from "../dto/RecommandationDto";
import type { ComparaisonScenariosDto, ScenarioAppliqueDto, ScenarioResumeDto, SimulationDto } from "../dto/SimulationDto";
import {
  versControles, versCoutPrevisionnel, versDemandeRegle, versDemandeRepas, versDemandeRetour, versGabarit, versMets, versModification, versPage,
  versParametresCout, versReferences, versRegle, versStrategie,
} from "../mappeur/mappeurComposition";
import { versMenuDuJour } from "../mappeur/mappeurMenuDuJour";
import { versPopularites } from "../mappeur/mappeurPopularite";
import { versDecision, versDemandeDecision, versRecommandations } from "../mappeur/mappeurRecommandation";
import {
  versComparaison, versDemandeScenario, versDemandeSimulation, versScenarioResume, versSimulation,
} from "../mappeur/mappeurSimulation";
import {
  versCalage, versCycle, versDemandeCycle, versJourCalendrier, versJourneeThematique, versPageCycles, versSite,
} from "../mappeur/mappeurMenu";

const MENU = "/api/v1/menu";
const CYCLES = `${MENU}/cycles`;
const REGLES = `${MENU}/regles`;
const TAILLE = 10;
/** Taille des pages de décisions (contrat VF-19). */
const TAILLE_DECISIONS = 20;
/** Taille des pages de scénarios enregistrés (VF-20). */
const TAILLE_SCENARIOS = 10;

function requete(parametres: Readonly<Record<string, string>>): string {
  return new URLSearchParams(Object.entries(parametres).filter(([, valeur]) => valeur !== "")).toString();
}

function cycle(id: string): string {
  return `${CYCLES}/${encodeURIComponent(id)}`;
}

export class MenuGatewayHttp implements MenuGateway {
  constructor(private readonly http: ClientHttp) {}

  async listerSites(): Promise<readonly Site[]> {
    return (await this.http.lire<readonly SiteDto[]>("/api/v1/installations")).map(versSite);
  }

  async listerJourneesThematiques(): Promise<readonly JourneeThematique[]> {
    return (await this.http.lire<readonly JourneeThematiqueDto[]>(`${MENU}/journees-thematiques`)).map(versJourneeThematique);
  }

  async lireCalage(siteId: string, debut: string): Promise<Calage> {
    return versCalage(await this.http.lire<CalageDto>(`${MENU}/calage?${requete({ siteId, debut })}`));
  }

  async listerCycles(siteId: string, page: number): Promise<PageListe<CycleResume>> {
    const parametres = requete({ siteId, page: String(page), taille: String(TAILLE) });
    return versPageCycles(await this.http.lire<PageCyclesDto>(`${CYCLES}?${parametres}`));
  }

  async creerCycle(nouveau: NouveauCycle): Promise<string> {
    return (await this.http.envoyer<IdentifiantCreeDto>(CYCLES, versDemandeCycle(nouveau))).id;
  }

  async lireCycle(id: string): Promise<Cycle> {
    return versCycle(await this.http.lire<CycleDto>(cycle(id)));
  }

  async prevoirException(id: string, exception: { readonly jour: string; readonly journeeThematiqueId: string }): Promise<void> {
    await this.http.remplacer<unknown>(`${cycle(id)}/exceptions/${encodeURIComponent(exception.jour)}`,
      { journeeThematiqueId: exception.journeeThematiqueId === "" ? null : exception.journeeThematiqueId });
  }

  async retirerException(id: string, jour: number): Promise<void> {
    await this.http.supprimer(`${cycle(id)}/exceptions/${String(jour)}`);
  }

  async lireCalendrier(id: string, du: string, au: string): Promise<readonly JourCalendrier[]> {
    return (await this.http.lire<CalendrierDto>(`${cycle(id)}/calendrier?${requete({ du, au })}`)).jours.map(versJourCalendrier);
  }

  async lireReferences(): Promise<ReferencesMenu> {
    return versReferences(await this.http.lire<ReferencesMenuDto>(`${MENU}/references`));
  }

  async listerMets(typePlatId: string, page: number): Promise<PageListe<MetsClasse>> {
    const parametres = requete({ typePlatId, page: String(page), taille: String(TAILLE) });
    return versPage(await this.http.lire<PageDto<MetsDto>>(`${MENU}/mets?${parametres}`), versMets);
  }

  async lireVariantesMets(recettes: readonly string[]): Promise<readonly GabaritMets[]> {
    const parametres = new URLSearchParams(recettes.map((recette) => ["recetteId", recette])).toString();
    return (await this.http.lire<readonly GabaritMetsDto[]>(`${MENU}/mets/variantes?${parametres}`)).map(versGabarit);
  }

  async lireParametresCout(): Promise<ParametresCout> {
    return versParametresCout(await this.http.lire<ParametresCoutDto>(`${MENU}/parametres-cout`));
  }

  async remplacerParametresCout(strategie: string, version: number): Promise<void> {
    await this.http.remplacer<unknown>(`${MENU}/parametres-cout`, { strategie }, version);
  }

  async composerRepas(id: string, saisie: SaisieRepas, version: number): Promise<void> {
    await this.http.remplacer<unknown>(`${cycle(id)}/repas`, versDemandeRepas(saisie), version);
  }

  async soumettreCycle(id: string, version: number): Promise<void> {
    await this.http.envoyer<unknown>(`${cycle(id)}/soumission`, undefined, version);
  }

  async approuverCycle(id: string, version: number): Promise<void> {
    await this.http.envoyer<unknown>(`${cycle(id)}/approbation`, undefined, version);
  }

  async retournerCycle(id: string, retour: RetourCycle, version: number): Promise<void> {
    await this.http.envoyer<unknown>(`${cycle(id)}/retour`, versDemandeRetour(retour.commentaire, retour.cellules), version);
  }

  async creerNouvelleVersion(id: string): Promise<string> {
    return (await this.http.envoyer<IdentifiantCreeDto>(`${cycle(id)}/nouvelle-version`, undefined)).id;
  }

  async lireControles(id: string): Promise<Controles> {
    return versControles(await this.http.lire<ControlesDto>(`${cycle(id)}/controles`));
  }

  async lireCoutPrevisionnel(id: string): Promise<CoutPrevisionnel> {
    return versCoutPrevisionnel(await this.http.lire<CoutPrevisionnelDto>(`${cycle(id)}/cout-previsionnel`));
  }

  async lirePopularites(id: string): Promise<PopularitesCycle> {
    return versPopularites(await this.http.lire<PopularitesCycleDto>(`${cycle(id)}/popularites`));
  }

  async listerModifications(id: string, page: number): Promise<PageListe<ModificationMenu>> {
    const parametres = requete({ page: String(page), taille: String(TAILLE) });
    return versPage(await this.http.lire<PageDto<ModificationMenuDto>>(`${cycle(id)}/modifications?${parametres}`), versModification);
  }

  async listerStrategies(): Promise<readonly Strategie[]> {
    return (await this.http.lire<readonly StrategieDto[]>(`${MENU}/strategies`)).map(versStrategie);
  }

  async listerRegles(): Promise<readonly Regle[]> {
    return (await this.http.lire<readonly RegleDto[]>(REGLES)).map(versRegle);
  }

  async creerRegle(saisie: SaisieRegle): Promise<string> {
    return (await this.http.envoyer<IdentifiantCreeDto>(REGLES, versDemandeRegle(saisie))).id;
  }

  async modifierRegle(id: string, saisie: SaisieRegle, version: number): Promise<void> {
    await this.http.remplacer<unknown>(`${REGLES}/${encodeURIComponent(id)}`, versDemandeRegle(saisie), version);
  }

  async classerMets(recetteId: string, familles: readonly string[], version: number): Promise<void> {
    await this.http.remplacer<unknown>(`${MENU}/mets/${encodeURIComponent(recetteId)}/familles`, { familles }, version);
  }

  async lireRecommandations(demande: DemandeRecommandations): Promise<Recommandations> {
    const parametres = requete({ strategie: demande.strategie, date: demande.date, horizonJours: demande.horizonJours.trim() });
    return versRecommandations(await this.http.lire<RecommandationsDto>(`${cycle(demande.cycleId)}/recommandations?${parametres}`));
  }

  async deciderRecommandation(id: string, decision: DecisionAPrendre): Promise<number> {
    const chemin = `${cycle(id)}/recommandations/decisions`;
    return (await this.http.envoyer<DecisionCreeeDto>(chemin, versDemandeDecision(decision), decision.version)).version;
  }

  async listerDecisions(id: string, page: number): Promise<PageListe<DecisionEnregistree>> {
    const parametres = requete({ page: String(page), taille: String(TAILLE_DECISIONS) });
    return versPage(await this.http.lire<PageDto<DecisionDto>>(`${cycle(id)}/recommandations/decisions?${parametres}`), versDecision);
  }

  async simuler(demande: DemandeSimulation): Promise<Simulation> {
    return versSimulation(await this.http.envoyer<SimulationDto>(`${cycle(demande.cycleId)}/simulations/calcul`,
      versDemandeSimulation(demande)));
  }

  async enregistrerScenario(nouveau: NouveauScenario): Promise<string> {
    return (await this.http.envoyer<IdentifiantCreeDto>(`${cycle(nouveau.demande.cycleId)}/simulations`, versDemandeScenario(nouveau))).id;
  }

  async listerScenarios(id: string, page: number): Promise<PageListe<ScenarioResume>> {
    const parametres = requete({ page: String(page), taille: String(TAILLE_SCENARIOS) });
    return versPage(await this.http.lire<PageDto<ScenarioResumeDto>>(`${cycle(id)}/simulations?${parametres}`), versScenarioResume);
  }

  async lireScenario(id: string, scenario: string): Promise<Simulation> {
    return versSimulation(await this.http.lire<SimulationDto>(`${cycle(id)}/simulations/${encodeURIComponent(scenario)}`));
  }

  async comparerScenarios(id: string, scenarios: readonly string[]): Promise<ComparaisonScenarios> {
    const parametres = requete({ ids: scenarios.join(",") });
    return versComparaison(await this.http.lire<ComparaisonScenariosDto>(`${cycle(id)}/simulations/comparaison?${parametres}`));
  }

  async appliquerScenario(id: string, scenario: string, version: number): Promise<number> {
    const chemin = `${cycle(id)}/simulations/${encodeURIComponent(scenario)}/application`;
    return (await this.http.envoyer<ScenarioAppliqueDto>(chemin, undefined, version)).version;
  }

  async lireMenuDuJour(siteId: string, jour: string): Promise<MenuDuJour> {
    const parametres = requete({ siteId, jour });
    const chemin = parametres === "" ? `${MENU}/menu-du-jour` : `${MENU}/menu-du-jour?${parametres}`;
    return versMenuDuJour(await this.http.lire<MenuDuJourDto>(chemin));
  }
}
