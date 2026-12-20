/** Retenus dans l'ordre d'affichage, puis les autres indicateurs offerts dans l'ordre de la plateforme (VF-56). */
export interface OrdreIndicateurs {
  readonly retenus: readonly string[];
  readonly autres: readonly string[];
}

/**
 * Ordre de départ : les indicateurs du profil dans son ordre, puis les autres disponibles. Un indicateur du profil que la plateforme
 * n'offre plus est écarté : il ne serait plus accepté à l'enregistrement.
 */
export function ordreInitial(disponibles: readonly string[], retenus: readonly string[]): OrdreIndicateurs {
  const offerts = retenus.filter((code) => disponibles.includes(code));
  return { retenus: offerts, autres: disponibles.filter((code) => !offerts.includes(code)) };
}

/** Déplace l'indicateur de rang `rang` d'un cran (-1 : monter, 1 : descendre) ; hors des bornes, l'ordre est inchangé. */
export function deplacer(retenus: readonly string[], rang: number, ecart: -1 | 1): readonly string[] {
  const cible = rang + ecart;
  const deplace = retenus[rang];
  const voisin = retenus[cible];
  if (deplace === undefined || voisin === undefined) return retenus;
  return retenus.map((code, position) => {
    if (position === rang) return voisin;
    return position === cible ? deplace : code;
  });
}

/** Coche ou décoche : un indicateur retenu s'ajoute en fin d'ordre ; décoché, il rejoint les autres dans l'ordre de la plateforme. */
export function basculer(disponibles: readonly string[], ordre: OrdreIndicateurs, code: string): OrdreIndicateurs {
  if (ordre.retenus.includes(code)) {
    const retenus = ordre.retenus.filter((retenu) => retenu !== code);
    return { retenus, autres: disponibles.filter((offert) => !retenus.includes(offert)) };
  }
  return { retenus: [...ordre.retenus, code], autres: ordre.autres.filter((autre) => autre !== code) };
}
