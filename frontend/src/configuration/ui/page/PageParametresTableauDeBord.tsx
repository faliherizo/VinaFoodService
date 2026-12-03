import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useTableauDeBord } from "../../application/cas-utilisation/useConfiguration";
import { CompositionTableau } from "../composant/CompositionTableau";

/** Composition du tableau de bord du tenant (MT-06 a, UI-44) : indicateurs retenus et leur ordre ; chacun reste soumis aux permissions. */
export function PageParametresTableauDeBord() {
  const { t } = useTranslation();
  const tableau = useTableauDeBord();
  const [version, setVersion] = useState(0);
  return (
    <main>
      <h1>{t("configuration.tableau.titre")}</h1>
      <p>{t("configuration.tableau.explication")}</p>
      {tableau.isPending && <p role="status">{t("commun.chargement")}</p>}
      {tableau.isError && <AlerteErreur erreur={tableau.error} />}
      {tableau.data !== undefined && (
        <CompositionTableau key={`${String(version)}-${tableau.data.indicateurs.join()}`} tableau={tableau.data}
          onEnregistre={() => { setVersion(version + 1); }} />
      )}
    </main>
  );
}
