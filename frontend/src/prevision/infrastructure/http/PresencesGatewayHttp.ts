import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { PrevisionPresencesGateway } from "../../application/port/PresencesGateway";
import type {
  Facteur, NouveauFacteur, ParametresPrevision, PeriodeSite, PrevisionPresences, ReglagePrevision, SaisiePresence, TypesPrevision,
} from "../../domaine/modele/Prevision";
import type { IdentifiantCreeDto } from "../dto/IdentifiantCreeDto";
import type { FacteurDto, ParametresPrevisionDto, PrevisionPresencesDto, TypesPrevisionDto } from "../dto/PrevisionDto";
import {
  versDemandeFacteur, versDemandeParametres, versDemandePresence, versFacteur, versParametres, versPrevision, versTypes,
} from "../mappeur/mappeurPresences";

const PREVISION = "/api/v1/prevision";

function parametresPeriode(periode: PeriodeSite): string {
  return new URLSearchParams({ siteId: periode.siteId, du: periode.du, au: periode.au }).toString();
}

export class PresencesGatewayHttp implements PrevisionPresencesGateway {
  constructor(private readonly http: ClientHttp) {}

  async prevoir(periode: PeriodeSite): Promise<PrevisionPresences> {
    return versPrevision(await this.http.lire<PrevisionPresencesDto>(`${PREVISION}/previsions?${parametresPeriode(periode)}`));
  }

  async saisirPresence(saisie: SaisiePresence): Promise<void> {
    await this.http.remplacer<unknown>(`${PREVISION}/presences-reelles`, versDemandePresence(saisie));
  }

  async listerTypes(): Promise<TypesPrevision> {
    return versTypes(await this.http.lire<TypesPrevisionDto>(`${PREVISION}/types`));
  }

  async listerFacteurs(periode: PeriodeSite): Promise<readonly Facteur[]> {
    return (await this.http.lire<readonly FacteurDto[]>(`${PREVISION}/facteurs?${parametresPeriode(periode)}`)).map(versFacteur);
  }

  async declarerFacteur(nouveau: NouveauFacteur): Promise<string> {
    return (await this.http.envoyer<IdentifiantCreeDto>(`${PREVISION}/facteurs`, versDemandeFacteur(nouveau))).id;
  }

  async retirerFacteur(id: string): Promise<void> {
    await this.http.supprimer(`${PREVISION}/facteurs/${encodeURIComponent(id)}`);
  }

  async lireParametres(): Promise<ParametresPrevision> {
    return versParametres(await this.http.lire<ParametresPrevisionDto>(`${PREVISION}/parametres`));
  }

  async remplacerParametres(reglage: ReglagePrevision, version: number): Promise<void> {
    await this.http.remplacer<unknown>(`${PREVISION}/parametres`, versDemandeParametres(reglage), version);
  }
}
