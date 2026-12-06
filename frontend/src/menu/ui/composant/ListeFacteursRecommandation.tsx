import type { useTranslation } from "react-i18next";
import type { FacteurRecommandation } from "../../domaine/modele/Recommandation";
import { texteFacteur } from "../../domaine/regle/recommandation";

interface Proprietes {
  readonly facteurs: readonly FacteurRecommandation[];
  readonly t: ReturnType<typeof useTranslation>["t"];
  readonly langue: string;
}

/** Facteurs publiés d'une recommandation (ADR 0104), en liste ; un code inconnu du client s'écrit tel que publié. */
export function ListeFacteursRecommandation({ facteurs, t, langue }: Proprietes) {
  return (
    <ul className="liste-a-utiliser">
      {facteurs.map((facteur, rang) => {
        const texte = texteFacteur(facteur, langue);
        return <li key={`${facteur.code}-${String(rang)}`}>{t(texte.cle, { ...texte.valeurs, defaultValue: `${facteur.code} : ${texte.valeurs.valeur}` })}</li>;
      })}
    </ul>
  );
}
