import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useDispositions } from "../../application/cas-utilisation/useRetention";
import type { CategorieRetention, Disposition } from "../../domaine/modele/Retention";
import { approbationDe } from "../../domaine/regle/approbation";

/** Ce que l'écran fait confirmer : demander la disposition d'une catégorie, ou approuver une demande en attente. */
export type ConfirmationDisposition =
  | { readonly nature: "demande"; readonly categorie: string }
  | { readonly nature: "approbation"; readonly disposition: string; readonly categorie: string };

/** État d'une demande : en attente, ou approuvée (par qui, quand, combien d'archives détruites). */
function useEtatDisposition(): (disposition: Disposition) => string {
  const { t, i18n } = useTranslation();
  const jour = new Intl.DateTimeFormat(i18n.language, { dateStyle: "short" });
  return (disposition) => {
    const approbation = approbationDe(disposition);
    return approbation === null ? t("retention.disposition.enAttente")
      : t("retention.disposition.approuvee", { par: approbation.par, le: jour.format(new Date(approbation.le)), volume: approbation.volume });
  };
}

/** Demandes de disposition, de la plus récente à la plus ancienne ; une demande en attente s'approuve ici. */
function TableauDispositions({ dispositions, onApprouver }: { readonly dispositions: readonly Disposition[];
  readonly onApprouver: (disposition: Disposition) => void }) {
  const { t, i18n } = useTranslation();
  const etat = useEtatDisposition();
  const jour = new Intl.DateTimeFormat(i18n.language, { dateStyle: "short" });
  return (
    <table>
      <caption>{t("retention.disposition.tableau")}</caption>
      <thead>
        <tr>
          <th scope="col">{t("retention.disposition.demandeeLe")}</th>
          <th scope="col">{t("retention.registre.categorie")}</th>
          <th scope="col">{t("retention.disposition.demandeePar")}</th>
          <th scope="col">{t("retention.disposition.etat")}</th>
          <th scope="col">{t("retention.disposition.actions")}</th>
        </tr>
      </thead>
      <tbody>
        {dispositions.map((disposition) => (
          <tr key={disposition.id}>
            <td>{jour.format(new Date(disposition.demandeeLe))}</td>
            <td>{t(`retention.categorie.${disposition.categorie}`)}</td>
            <td>{disposition.demandeePar}</td>
            <td>{etat(disposition)}</td>
            <td>{approbationDe(disposition) === null && (
              <button type="button" onClick={() => { onApprouver(disposition); }}>
                {t("retention.disposition.approuver", { categorie: t(`retention.categorie.${disposition.categorie}`) })}
              </button>
            )}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

/**
 * Dispositions des archives cliniques et de surveillance (MT-08 c, règle 4, CA-2) : une personne demande, une autre approuve ; seule
 * l'approbation détruit, et l'opération est consignée au registre.
 */
export function SectionDispositions({ categories, onConfirmer }: { readonly categories: readonly CategorieRetention[];
  readonly onConfirmer: (confirmation: ConfirmationDisposition) => void }) {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const dispositions = useDispositions(page);
  return (
    <section aria-labelledby="titre-dispositions">
      <h2 id="titre-dispositions">{t("retention.disposition.titre")}</h2>
      <p>{t("retention.disposition.explication")}</p>
      <div className="actions">
        {categories.filter((categorie) => categorie.estProtegee).map((categorie) => (
          <button key={categorie.nom} type="button" onClick={() => { onConfirmer({ nature: "demande", categorie: categorie.nom }); }}>
            {t("retention.disposition.demander", { categorie: t(`retention.categorie.${categorie.nom}`) })}
          </button>
        ))}
      </div>
      {dispositions.isError && <AlerteErreur erreur={dispositions.error} />}
      {dispositions.data?.total === 0 && <p>{t("retention.disposition.aucune")}</p>}
      {dispositions.data !== undefined && dispositions.data.total > 0 && (
        <>
          <TableauDispositions dispositions={dispositions.data.elements} onApprouver={(disposition) => {
            onConfirmer({ nature: "approbation", disposition: disposition.id, categorie: disposition.categorie });
          }} />
          <Pagination page={dispositions.data.page} totalPages={dispositions.data.totalPages} onChanger={setPage} />
        </>
      )}
    </section>
  );
}
