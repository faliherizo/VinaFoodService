import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useRegistrePurges } from "../../application/cas-utilisation/useRetention";
import type { PurgeConsignee } from "../../domaine/modele/Retention";

interface Proprietes {
  readonly purges: readonly PurgeConsignee[];
}

/** Opérations consignées, de la plus récente à la plus ancienne : catégorie, famille, opération, date limite, volume, auteur. */
export function RegistrePurges({ purges }: Proprietes) {
  const { t, i18n } = useTranslation();
  const moment = new Intl.DateTimeFormat(i18n.language, { dateStyle: "short", timeStyle: "medium" });
  const jour = new Intl.DateTimeFormat(i18n.language, { dateStyle: "short" });
  return (
    <table>
      <caption>{t("retention.registre.tableau")}</caption>
      <thead>
        <tr>
          <th scope="col">{t("retention.registre.executeeLe")}</th>
          <th scope="col">{t("retention.registre.categorie")}</th>
          <th scope="col">{t("retention.registre.operation")}</th>
          <th scope="col">{t("retention.registre.avant")}</th>
          <th scope="col">{t("retention.registre.detruites")}</th>
          <th scope="col">{t("retention.registre.acteur")}</th>
        </tr>
      </thead>
      <tbody>
        {purges.map((purge) => (
          <tr key={purge.id}>
            <td>{moment.format(new Date(purge.executeeLe))}</td>
            <td>{t("retention.categorieDeFamille", { categorie: t(`retention.categorie.${purge.categorie}`),
              famille: t(`retention.famille.${purge.famille}`) })}</td>
            <td>{t(`retention.operation.${purge.operation}`)}</td>
            <td>{jour.format(new Date(purge.avant))}</td>
            <td>{purge.detruites}</td>
            <td>{purge.acteur === "tache-planifiee" ? t("retention.registre.tache") : purge.acteur}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

/** Registre des opérations de conservation, paginé côté serveur (MT-08 b et c, règle 3). */
export function SectionRegistre() {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const purges = useRegistrePurges(page);
  return (
    <section aria-labelledby="titre-registre">
      <h2 id="titre-registre">{t("retention.registre.titre")}</h2>
      {purges.isError && <AlerteErreur erreur={purges.error} />}
      {purges.data?.total === 0 && <p>{t("retention.registre.aucune")}</p>}
      {purges.data !== undefined && purges.data.total > 0 && (
        <>
          <RegistrePurges purges={purges.data.elements} />
          <Pagination page={purges.data.page} totalPages={purges.data.totalPages} onChanger={setPage} />
        </>
      )}
    </section>
  );
}
