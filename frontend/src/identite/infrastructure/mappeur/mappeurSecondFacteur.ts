import type { IssueAuthentification } from "../../domaine/modele/SecondFacteur";
import type { IssueAuthentificationDto } from "../dto/SecondFacteurDto";

/** 201 `{jeton, expireLe}` → session ; 202 `{defi, expireLe}` → second facteur à présenter (VM-06 §4). */
export function versIssueAuthentification(dto: IssueAuthentificationDto): IssueAuthentification {
  return "defi" in dto ? { nature: "defi", defi: { defi: dto.defi, expireLe: dto.expireLe } } : { nature: "session", jeton: dto.jeton };
}
