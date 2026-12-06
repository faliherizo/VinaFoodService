import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { PrevisionPresencesGateway } from "../../application/port/PresencesGateway";
import type {
  Facteur, NouveauFacteur, ParametresPrevision, PeriodeSite, PrevisionPresences, ReglagePrevision, SaisiePresence, TypesPrevision,
} from "../../domaine/modele/Prevision";
import type { DemandePopularite, ParametresPopularite, PopulariteSite, ReglagePopularite } from "../../domaine/modele/Popularite";
import type { DemandeQuantites, ParametresQuantites, QuantitesRepas, ReglageQuantites } from "../../domaine/modele/Quantites";
import type { IdentifiantCreeDto } from "../dto/IdentifiantCreeDto";
import type { ParametresPopulariteDto, PopulariteSiteDto } from "../dto/PopulariteDto";
import type { ParametresQuantitesDto, QuantitesRepasDto } from "../dto/QuantitesDto";
import type { FacteurDto, ParametresPrevisionDto, PrevisionPresencesDto, TypesPrevisionDto } from "../dto/PrevisionDto";
import {
  versDemandeFacteur, versDemandeParametres, versDemandePresence, versFacteur, versParametres, versPrevision, versTypes,
} from "../mappeur/mappeurPresences";
import { versDemandeParametresPopularite, versParametresPopularite, versPopulariteSite } from "../mappeur/mappeurPopularite";
import { versDemandeParametresQuantites, versParametresQuantites, versQuantites } from "../mappeur/mappeurQuantites";

const PREVISION = "/api/v1/prevision";

function parametresPeriode(periode: PeriodeSite): string {
  return new URLSearchParams({ siteId: periode.siteId, du: periode.du, au: periode.au }).toString();
}

/** Site, repas et jour ; chaque type de plat de la configuration en paramètre répété (aucun : la plus observée). */
function parametresPopularite(demande: DemandePopularite): string {
  const parametres = new URLSearchParams({ siteId: demande.siteId, typeRepasId: demande.typeRepasId });
  if (demande.jour !== "") parametres.append("jour", demande.jour);
  demande.typesPlat.forEach((type) => parametres.append("typesPlat", type));
  return parametres.toString();
}

/** Site, repas et jour ; chaque mets à ajouter au menu en paramètre répété (aucun : ceux du menu approuvé). */
function parametresQuantites(demande: DemandeQuantites): string {
  const parametres = new URLSearchParams({ siteId: demande.siteId, typeRepasId: demande.typeRepasId });
  if (demande.jour !== "") parametres.append("jour", demande.jour);
  demande.recettes.forEach((recette) => parametres.append("recettes", recette));
  return parametres.toString();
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

  async lirePopularite(demande: DemandePopularite): Promise<PopulariteSite> {
    return versPopulariteSite(await this.http.lire<PopulariteSiteDto>(`${PREVISION}/popularites?${parametresPopularite(demande)}`));
  }

  async lireParametresPopularite(): Promise<ParametresPopularite> {
    return versParametresPopularite(await this.http.lire<ParametresPopulariteDto>(`${PREVISION}/popularite/parametres`));
  }

  async remplacerParametresPopularite(reglage: ReglagePopularite, version: number): Promise<void> {
    await this.http.remplacer<unknown>(`${PREVISION}/popularite/parametres`, versDemandeParametresPopularite(reglage), version);
  }

  async lireQuantites(demande: DemandeQuantites): Promise<QuantitesRepas> {
    return versQuantites(await this.http.lire<QuantitesRepasDto>(`${PREVISION}/quantites?${parametresQuantites(demande)}`));
  }

  async lireParametresQuantites(): Promise<ParametresQuantites> {
    return versParametresQuantites(await this.http.lire<ParametresQuantitesDto>(`${PREVISION}/quantites/parametres`));
  }

  async remplacerParametresQuantites(reglage: ReglageQuantites, version: number): Promise<void> {
    await this.http.remplacer<unknown>(`${PREVISION}/quantites/parametres`, versDemandeParametresQuantites(reglage), version);
  }
}
