import { useTranslation } from "react-i18next";
import { Link } from "react-router";
import type { ReactNode } from "react";
import { RangeeIndicateurs } from "../composant/Indicateurs";

const ACCES_RAPIDES = [["/administration/catalogues", "catalogues"], ["/administration/installations", "installations"],
  ["/administration/acces", "acces"]] as const;

/**
 * Tableau de bord régional (UI-01) : indicateurs de la portée de l'utilisateur, fournis par chaque module (composés par les routes) (un indicateur dont la
 * permission manque est « non disponible »), et accès rapides aux vues de travail. Les indicateurs par installation et les
 * tendances relèvent de ST-08 ; les tableaux de bord configurables, de MT-06.
 */
export function PageTableauDeBord({ indicateurs }: { readonly indicateurs: ReactNode }) {
  const { t } = useTranslation();
  return (
    <main>
      <h1>{t("application.tableauDeBord")}</h1>
      <p>{t("application.tableau.explication")}</p>
      <RangeeIndicateurs libelle={t("application.tableau.indicateurs")}>
        {indicateurs}
      </RangeeIndicateurs>
      <section aria-labelledby="titre-acces-rapides">
        <h2 id="titre-acces-rapides">{t("application.tableau.accesRapides")}</h2>
        <ul>
          {ACCES_RAPIDES.map(([chemin, vue]) => <li key={chemin}><Link to={chemin}>{t(`application.${vue}`)}</Link></li>)}
        </ul>
      </section>
    </main>
  );
}
