import { useState } from "react";
import { useTranslation } from "react-i18next";
import { formaterListe, formaterNombre } from "../../../commun/domaine/regle/formatsLocaux";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useGroupesProvisionnes } from "../../application/cas-utilisation/useFederation";
import { useRoles } from "../../application/cas-utilisation/useLecturesAcces";
import type { GroupeProvisionne } from "../../domaine/modele/Federation";

interface Proprietes {
  /** Absent sans `identite.administrer` : la liaison des rôles n'est pas proposée. */
  readonly onRoles?: ((groupe: GroupeProvisionne) => void) | undefined;
}

interface ProprietesTableau {
  readonly groupes: readonly GroupeProvisionne[];
  readonly onRoles?: ((groupe: GroupeProvisionne) => void) | undefined;
}

/** Groupes d'une page ; un rôle est nommé par son code et son nom, à défaut par son identifiant. */
function TableauGroupes({ groupes, onRoles }: ProprietesTableau) {
  const { t, i18n } = useTranslation();
  const roles = useRoles();
  const nomRole = (id: string) => {
    const role = roles.data?.find((candidat) => candidat.id === id);
    return role === undefined ? id : `${role.code} — ${role.nom}`;
  };
  return (
    <table>
      <thead>
        <tr>
          <th scope="col">{t("federation.groupes.colonne.nom")}</th>
          <th scope="col">{t("federation.groupes.colonne.membres")}</th>
          <th scope="col">{t("federation.groupes.colonne.roles")}</th>
          {onRoles !== undefined && <th scope="col">{t("federation.colonne.actions")}</th>}
        </tr>
      </thead>
      <tbody>
        {groupes.map((groupe) => (
          <tr key={groupe.id}>
            <td>{groupe.nom}</td>
            <td>{formaterNombre(groupe.nombreMembres, i18n.language)}</td>
            <td>{groupe.roleIds.length === 0 ? t("federation.groupes.aucunRole") : formaterListe(groupe.roleIds.map(nomRole), i18n.language)}</td>
            {onRoles !== undefined && (
              <td>
                <button type="button" onClick={() => { onRoles(groupe); }}>{t("federation.groupes.roles", { groupe: groupe.nom })}</button>
              </td>
            )}
          </tr>
        ))}
      </tbody>
    </table>
  );
}

/**
 * Groupes provisionnés (VF-26, ENF-09, ADR 0111) : le répertoire du client décide des membres ; l'administration lie à chaque groupe
 * des rôles du tenant. Les rôles d'une personne sont l'union de ceux de ses groupes, recalculés à chaque changement.
 */
export function SectionGroupesProvisionnes({ onRoles }: Proprietes) {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const groupes = useGroupesProvisionnes(page);
  const lus = groupes.data;
  return (
    <section aria-labelledby="titre-groupes-provisionnes">
      <h2 id="titre-groupes-provisionnes">{t("federation.groupes.titre")}</h2>
      <p>{t("federation.groupes.explication")}</p>
      {groupes.isPending && <p role="status">{t("commun.chargement")}</p>}
      {groupes.isError && <AlerteErreur erreur={groupes.error} />}
      {lus?.elements.length === 0 && <p>{t("federation.groupes.aucun")}</p>}
      {lus !== undefined && lus.elements.length > 0 && (
        <>
          <TableauGroupes groupes={lus.elements} onRoles={onRoles} />
          <Pagination page={lus.page} totalPages={lus.totalPages} onChanger={setPage} />
        </>
      )}
    </section>
  );
}
