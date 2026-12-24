import type { CauseSansCout, CoutRecette, CoutVersion, IntervalleCout, LigneCoutRecette, SiteCout } from "../../domaine/modele/Cout";
import type { CoutRecetteDto, CoutVersionDto, LigneCoutRecetteDto, SiteCoutDto } from "../dto/CoutDto";

const INTERVALLES: readonly string[] = ["MOINS_CHER", "NEUTRE", "PLUS_CHER"];

export function versSiteCout(dto: SiteCoutDto): SiteCout {
  return { id: dto.id, code: dto.code, nom: dto.nom };
}

function versIntervalle(valeur: string | null | undefined): IntervalleCout | null {
  return valeur !== null && valeur !== undefined && INTERVALLES.includes(valeur) ? valeur as IntervalleCout : null;
}

/** Une ligne sans coût a toujours une cause : sans conversion si le contrat la nomme, sinon sans prix. */
function versCause(dto: LigneCoutRecetteDto): CauseSansCout | null {
  if (dto.cout !== null && dto.cout !== undefined) return null;
  return dto.cause === "SANS_CONVERSION" ? "SANS_CONVERSION" : "SANS_PRIX";
}

function versLigne(dto: LigneCoutRecetteDto): LigneCoutRecette {
  return { rang: dto.rang, denree: dto.denree ?? null, cout: dto.cout ?? null, cause: versCause(dto), fournisseur: dto.offre?.fournisseur ?? null };
}

export function versCoutRecette(dto: CoutRecetteDto): CoutRecette {
  return { recetteId: dto.recetteId, portions: dto.portions, cout: dto.cout, coutParPortion: dto.coutParPortion, estPartiel: dto.estPartiel,
    devise: dto.devise, intervalle: versIntervalle(dto.intervalle), lignes: (dto.lignes ?? []).map(versLigne) };
}

export function versCoutVersion(dto: CoutVersionDto): CoutVersion {
  return { cout: versCoutRecette(dto.cout), lotPortions: dto.lot.portions, lotCout: dto.lot.cout };
}
