import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { MenuGateway } from "../../application/port/MenuGateway";
import type {
  Calage, Cycle, CycleResume, JourCalendrier, JourneeThematique, NouveauCycle, PageListe, Site,
} from "../../domaine/modele/Cycle";
import type { CalageDto, CalendrierDto, JourneeThematiqueDto, SiteDto } from "../dto/CalendrierDto";
import type { CycleDto, IdentifiantCreeDto, PageCyclesDto } from "../dto/CycleDto";
import {
  versCalage, versCycle, versDemandeCycle, versJourCalendrier, versJourneeThematique, versPageCycles, versSite,
} from "../mappeur/mappeurMenu";

const MENU = "/api/v1/menu";
const CYCLES = `${MENU}/cycles`;
const TAILLE = 10;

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
}
