import type { PolitiqueMotDePasse } from "../../domaine/modele/ConnexionLocale";
import type { ReglesMotDePasseDto } from "../dto/ConnexionLocaleDto";

/** Règles reçues de l'API → politique annoncée par l'écran de définition du mot de passe. */
export function versPolitiqueMotDePasse(dto: ReglesMotDePasseDto): PolitiqueMotDePasse {
  return { longueurMinimale: dto.longueurMinimale };
}
