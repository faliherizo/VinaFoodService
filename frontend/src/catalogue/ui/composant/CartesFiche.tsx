import { useTranslation } from "react-i18next";
import type { Denree, References } from "../../domaine/modele/Denree";
import { TexteAllergenes } from "./TexteAllergenes";

interface Proprietes {
  readonly denree: Denree;
  readonly references: References;
}

/** Cartes de la fiche : allergènes et intolérances (en texte), source des valeurs nutritives. */
export function CartesFiche({ denree, references }: Proprietes) {
  const { t } = useTranslation();
  return (
    <div className="cartes-fiche">
      <section aria-labelledby="carte-allergenes">
        <h2 id="carte-allergenes">{t("catalogue.allergenes.titre")}</h2>
        <p><TexteAllergenes allergenes={denree.allergenes} references={references.allergenes} /></p>
      </section>
      <section aria-labelledby="carte-source">
        <h2 id="carte-source">{t("catalogue.nutrition.carteSource")}</h2>
        <p>{denree.valeursNutritives?.source ?? t("catalogue.nutrition.sourceInconnue")}</p>
      </section>
    </div>
  );
}
