import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { CoutRecetteGateway } from "../../application/port/CoutRecetteGateway";
import type { CoutRecette, CoutVersion, DemandeCoutVersion, SiteCout } from "../../domaine/modele/Cout";
import type { CoutRecetteDto, CoutVersionDto, SiteCoutDto } from "../dto/CoutDto";
import { versCoutRecette, versCoutVersion, versSiteCout } from "../mappeur/mappeurCout";
import { versParametresSubstitution } from "../mappeur/mappeurRecette";

const COUTS = "/api/v1/couts/recettes";

/** Coût des recettes sur l'API (VF-88) : une requête par page du bottin, une par version affichée. */
export class CoutRecetteGatewayHttp implements CoutRecetteGateway {
  constructor(private readonly http: ClientHttp) {}

  async listerSites(): Promise<readonly SiteCout[]> {
    return (await this.http.lire<readonly SiteCoutDto[]>("/api/v1/installations")).map(versSiteCout);
  }

  async lireCoutsBottin(siteId: string, recetteIds: readonly string[]): Promise<readonly CoutRecette[]> {
    const parametres = new URLSearchParams({ siteId });
    recetteIds.forEach((id) => { parametres.append("recetteId", id); });
    return (await this.http.lire<readonly CoutRecetteDto[]>(`${COUTS}/selection?${parametres.toString()}`)).map(versCoutRecette);
  }

  async lireCoutVersion(id: string, numero: number, demande: DemandeCoutVersion): Promise<CoutVersion> {
    const parametres = new URLSearchParams({ siteId: demande.siteId });
    if (demande.portions !== null) parametres.append("portions", String(demande.portions));
    versParametresSubstitution(demande.substitutions).forEach((choix) => { parametres.append("substitution", choix); });
    const chemin = `${COUTS}/${encodeURIComponent(id)}/versions/${String(numero)}?${parametres.toString()}`;
    return versCoutVersion(await this.http.lire<CoutVersionDto>(chemin));
  }
}
