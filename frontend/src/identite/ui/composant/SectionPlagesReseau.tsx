import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { usePlagesReseau } from "../../application/cas-utilisation/useAnnuaire";
import type { PlageReseau } from "../../domaine/modele/Annuaire";

interface Proprietes {
  /** Absents sans `identite.administrer` : ajout et retrait ne sont pas proposés. */
  readonly onAjouter?: (() => void) | undefined;
  readonly onRetirer?: ((plage: PlageReseau) => void) | undefined;
}

interface ProprietesTableau {
  readonly plages: readonly PlageReseau[];
  readonly onRetirer?: ((plage: PlageReseau) => void) | undefined;
}

function TableauPlages({ plages, onRetirer }: ProprietesTableau) {
  const { t } = useTranslation();
  return (
    <table>
      <thead>
        <tr>
          <th scope="col">{t("annuaire.reseaux.colonne.plage")}</th>
          <th scope="col">{t("annuaire.reseaux.colonne.libelle")}</th>
          {onRetirer !== undefined && <th scope="col">{t("annuaire.colonne.actions")}</th>}
        </tr>
      </thead>
      <tbody>
        {plages.map((plage) => (
          <tr key={plage.id}>
            <td>{plage.plage}</td>
            <td>{plage.libelle}</td>
            {onRetirer !== undefined && (
              <td>
                <button type="button" onClick={() => { onRetirer(plage); }}>{t("annuaire.reseaux.retirer", { plage: plage.plage })}</button>
              </td>
            )}
          </tr>
        ))}
      </tbody>
    </table>
  );
}

/** Plages réseau internes de l'organisme (VM-06, CA-7) : hors de ces plages, le second facteur est exigé ; sans plage, partout. */
export function SectionPlagesReseau({ onAjouter, onRetirer }: Proprietes) {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const plages = usePlagesReseau(page);
  const lues = plages.data;
  return (
    <section aria-labelledby="titre-plages-reseau">
      <h2 id="titre-plages-reseau">{t("annuaire.reseaux.titre")}</h2>
      <p>{t("annuaire.reseaux.explication")}</p>
      {onAjouter !== undefined && <button type="button" onClick={onAjouter}>{t("annuaire.reseaux.ajouter")}</button>}
      {plages.isPending && <p role="status">{t("commun.chargement")}</p>}
      {plages.isError && <AlerteErreur erreur={plages.error} />}
      {lues?.elements.length === 0 && <p>{t("annuaire.reseaux.aucune")}</p>}
      {lues !== undefined && lues.elements.length > 0 && (
        <>
          <TableauPlages plages={lues.elements} onRetirer={onRetirer} />
          <Pagination page={lues.page} totalPages={lues.totalPages} onChanger={setPage} />
        </>
      )}
    </section>
  );
}
