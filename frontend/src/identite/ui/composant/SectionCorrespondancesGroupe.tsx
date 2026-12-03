import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useCorrespondancesGroupe } from "../../application/cas-utilisation/useAnnuaire";
import { useRoles } from "../../application/cas-utilisation/useLecturesAcces";
import type { CorrespondanceGroupe } from "../../domaine/modele/Annuaire";

interface Proprietes {
  /** Absents sans `identite.administrer` : ajout et retrait ne sont pas proposés. */
  readonly onAjouter?: (() => void) | undefined;
  readonly onRetirer?: ((correspondance: CorrespondanceGroupe) => void) | undefined;
}

interface ProprietesTableau {
  readonly correspondances: readonly CorrespondanceGroupe[];
  readonly onRetirer?: ((correspondance: CorrespondanceGroupe) => void) | undefined;
}

/** Correspondances d'une page ; le rôle est nommé par son code et son nom, à défaut par son identifiant. */
function TableauCorrespondances({ correspondances, onRetirer }: ProprietesTableau) {
  const { t } = useTranslation();
  const roles = useRoles();
  const nomRole = (id: string) => {
    const role = roles.data?.find((candidat) => candidat.id === id);
    return role === undefined ? id : `${role.code} — ${role.nom}`;
  };
  return (
    <table>
      <thead>
        <tr>
          <th scope="col">{t("annuaire.groupes.colonne.groupe")}</th>
          <th scope="col">{t("annuaire.groupes.colonne.role")}</th>
          {onRetirer !== undefined && <th scope="col">{t("annuaire.colonne.actions")}</th>}
        </tr>
      </thead>
      <tbody>
        {correspondances.map((correspondance) => (
          <tr key={correspondance.id}>
            <td>{correspondance.groupe}</td>
            <td>{nomRole(correspondance.roleId)}</td>
            {onRetirer !== undefined && (
              <td>
                <button type="button" onClick={() => { onRetirer(correspondance); }}>
                  {t("annuaire.groupes.retirer", { groupe: correspondance.groupe })}
                </button>
              </td>
            )}
          </tr>
        ))}
      </tbody>
    </table>
  );
}

/**
 * Correspondances groupe de l'Active Directory → rôle du tenant (VM-06, CA-5, EF-31) : les rôles d'une personne de l'annuaire sont
 * relus à chaque connexion ; un groupe retiré dans l'AD retire le rôle à la connexion suivante.
 */
export function SectionCorrespondancesGroupe({ onAjouter, onRetirer }: Proprietes) {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const correspondances = useCorrespondancesGroupe(page);
  const lues = correspondances.data;
  return (
    <section aria-labelledby="titre-groupes-annuaire">
      <h2 id="titre-groupes-annuaire">{t("annuaire.groupes.titre")}</h2>
      <p>{t("annuaire.groupes.explication")}</p>
      {onAjouter !== undefined && <button type="button" onClick={onAjouter}>{t("annuaire.groupes.ajouter")}</button>}
      {correspondances.isPending && <p role="status">{t("commun.chargement")}</p>}
      {correspondances.isError && <AlerteErreur erreur={correspondances.error} />}
      {lues?.elements.length === 0 && <p>{t("annuaire.groupes.aucune")}</p>}
      {lues !== undefined && lues.elements.length > 0 && (
        <>
          <TableauCorrespondances correspondances={lues.elements} onRetirer={onRetirer} />
          <Pagination page={lues.page} totalPages={lues.totalPages} onChanger={setPage} />
        </>
      )}
    </section>
  );
}
