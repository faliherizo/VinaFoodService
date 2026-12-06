import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useControleHebdomadaire } from "../../application/cas-utilisation/useControlePrix";
import type { FiltresControle, LigneControlee, ReferencesControle } from "../../domaine/modele/ControlePrix";
import { IndicateursControlePrix } from "./IndicateursControlePrix";
import { TableauLignesControlees } from "./TableauLignesControlees";
import { useFormatJour } from "./useFormatsControle";

interface Proprietes {
  readonly filtres: FiltresControle;
  readonly references: ReferencesControle;
  readonly onDemander?: (ligne: LigneControlee) => void;
}

/** Une semaine contrôlée : période, indicateurs, puis une page des lignes, avec ses états vides propres. */
export function PanneauLignesControlees({ filtres, references, onDemander }: Proprietes) {
  const { t } = useTranslation();
  const jour = useFormatJour();
  const [page, setPage] = useState(1);
  const controle = useControleHebdomadaire(filtres, page);
  if (controle.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (controle.isError) return <AlerteErreur erreur={controle.error} />;
  const { indicateurs, lignes } = controle.data;
  return (
    <>
      <p className="periode-controle">{t("controlePrix.periode", { du: jour(controle.data.du), au: jour(controle.data.au) })}</p>
      <IndicateursControlePrix indicateurs={indicateurs} parametres={references.parametres} />
      {indicateurs.facturesControlees === 0 && <p>{t("controlePrix.vide.factures")}</p>}
      {indicateurs.facturesControlees > 0 && lignes.elements.length === 0 && <p>{t("controlePrix.vide.ecarts")}</p>}
      {lignes.elements.length > 0 && (
        <>
          <TableauLignesControlees lignes={lignes.elements} {...(onDemander === undefined ? {} : { onDemander })} />
          <Pagination page={page} totalPages={lignes.totalPages} onChanger={setPage} />
        </>
      )}
    </>
  );
}
