import { AuthentificationNavigateur } from "../commun/infrastructure/authentification/AuthentificationNavigateur";

/** Session réelle de l'onglet sur un stockage en mémoire, ouverte par ce jeton ou fermée (jeton vide). */
export function sessionOnglet(jeton: string): AuthentificationNavigateur {
  const valeurs = new Map<string, string>();
  return new AuthentificationNavigateur({ getItem: (cle) => valeurs.get(cle) ?? null, setItem: (cle, valeur) => { valeurs.set(cle, valeur); } },
    jeton);
}
