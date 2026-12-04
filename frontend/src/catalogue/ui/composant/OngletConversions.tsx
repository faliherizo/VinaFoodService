import { useTranslation } from "react-i18next";
import { formaterNombre } from "../../../commun/domaine/regle/formatsLocaux";
import type { Denree, References } from "../../domaine/modele/Denree";
import { libelleReference } from "../../domaine/regle/references";

interface Proprietes {
  readonly denree: Denree;
  readonly references: References;
}

/** Onglet « Conversions d'unités » (ADR 0103) : « 1 ml = 0,001 l », toujours vers l'unité principale. */
export function OngletConversions({ denree, references }: Proprietes) {
  const { t, i18n } = useTranslation();
  if (denree.conversions.length === 0) return <p>{t("catalogue.conversions.aucune")}</p>;
  const unite = (id: string) => libelleReference(references.unites, id, i18n.language);
  return (
    <ul className="liste-conversions">
      {denree.conversions.map((conversion) => (
        <li key={conversion.uniteId}>
          {t("catalogue.conversions.egalite", { unite: unite(conversion.uniteId), facteur: formaterNombre(conversion.facteur, i18n.language),
            principale: unite(denree.unitePrincipaleId) })}
        </li>
      ))}
    </ul>
  );
}
