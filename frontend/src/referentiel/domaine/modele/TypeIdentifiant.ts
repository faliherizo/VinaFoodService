export type Sensibilite = "FAIBLE" | "MODEREE" | "ELEVEE";

/** Type d'identifiant d'une personne configuré par le tenant (ADR 0006) : libellés par langue, jamais une liste du code. */
export interface TypeIdentifiant {
  readonly id: string;
  readonly code: string;
  readonly libelles: Readonly<Record<string, string>>;
  readonly sensibilite: Sensibilite;
  readonly estActif: boolean;
}

/** Libellé dans la langue demandée, à défaut dans la langue de référence, à défaut le code. */
export function libelleDe(type: TypeIdentifiant, langue: string): string {
  return type.libelles[langue] ?? type.libelles["fr-CA"] ?? type.code;
}
