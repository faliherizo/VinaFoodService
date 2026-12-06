import { formaterDateCivile } from "../../../commun/domaine/regle/formatsLocaux";
import type { Reference, ReemploiSurplus } from "../modele/Production";
import { libelleReference } from "./production";

/** Texte d'un réemploi : clé de traduction `production.surplus.reemploiMenu.<cas>` et ses valeurs selon la langue. */
export interface TexteReemploi {
  readonly cle: string;
  readonly valeurs: Readonly<Record<string, string>>;
}

const PREFIXE = "production.surplus.reemploiMenu";

/** Repas daté du réemploi, s'il est connu : date selon la langue et type de repas nommé. */
function repasDate(reemploi: ReemploiSurplus, typesRepas: readonly Reference[], langue: string): Readonly<Record<string, string>> | null {
  if (reemploi.date === null) return null;
  return { date: formaterDateCivile(reemploi.date, langue), repas: libelleReference(typesRepas, reemploi.typeRepasId, langue) };
}

/**
 * Texte du réemploi d'un surplus (EF-48, maquette 15) : « Proposé : date · repas », « Accepté par le conseiller », « Refusé »,
 * ou « Aucun réemploi trouvé — congeler avant le … ».
 */
export function texteReemploi(reemploi: ReemploiSurplus, typesRepas: readonly Reference[], langue: string): TexteReemploi {
  const repas = repasDate(reemploi, typesRepas, langue);
  switch (reemploi.etat) {
    case "PROPOSE":
      return repas === null ? { cle: `${PREFIXE}.proposeSansDate`, valeurs: {} } : { cle: `${PREFIXE}.propose`, valeurs: repas };
    case "ACCEPTE":
      return repas === null ? { cle: `${PREFIXE}.accepteSansDate`, valeurs: {} } : { cle: `${PREFIXE}.accepte`, valeurs: repas };
    case "REFUSE":
      return { cle: `${PREFIXE}.refuse`, valeurs: {} };
    case "AUCUN":
      return reemploi.congelerAvant === null ? { cle: `${PREFIXE}.aucun`, valeurs: {} }
        : { cle: `${PREFIXE}.aucunCongeler`, valeurs: { date: formaterDateCivile(reemploi.congelerAvant, langue) } };
  }
}
