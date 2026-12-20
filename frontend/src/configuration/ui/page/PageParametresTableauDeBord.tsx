import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useTableauDeBord } from "../../application/cas-utilisation/useConfiguration";
import { CompositionTableau } from "../composant/CompositionTableau";
import { ProfilsComposition } from "../composant/ProfilsComposition";
import { ModaleProfil } from "../modale/ModaleProfil";
import type { ProfilComposition } from "../../domaine/modele/Session";

/**
 * Composition du tableau de bord du tenant (MT-06 a, UI-44) : indicateurs retenus et leur ordre ; chacun reste soumis aux permissions.
 * Les profils de composition rattachés aux rôles la remplacent pour les personnes qu'ils concernent (VF-52).
 */
export function PageParametresTableauDeBord() {
  const { t } = useTranslation();
  const tableau = useTableauDeBord();
  const [version, setVersion] = useState(0);
  const [edition, setEdition] = useState<{ readonly profil: ProfilComposition | null } | null>(null);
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
      {tableau.data !== undefined && <ProfilsComposition tableau={tableau.data} onEditer={(profil) => { setEdition({ profil }); }} />}
      {tableau.data !== undefined && edition !== null && (
        <ModaleProfil tableau={tableau.data} profil={edition.profil} onFermer={() => { setEdition(null); }} />
      )}
    </main>
  );
}
