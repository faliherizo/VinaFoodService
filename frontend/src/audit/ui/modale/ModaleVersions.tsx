import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useVersions } from "../../application/cas-utilisation/useLecturesAudit";
import { familleDe, type EntreeJournal, type VersionJournal } from "../../domaine/modele/Journal";

function Version({ version }: { readonly version: VersionJournal }) {
  const { t } = useTranslation();
  const { entree } = version;
  return (
    <section aria-label={t("audit.versions.version", { version: entree.version })}>
      <h3>{t("audit.versions.entete", { version: entree.version, domaine: entree.domaine, acteur: entree.acteur })}</h3>
      {version.ecarts.length === 0 ? <p>{t("audit.versions.premiere")}</p> : (
        <table>
          <caption>{t("audit.versions.ecarts", { version: entree.version })}</caption>
          <thead>
            <tr>
              <th scope="col">{t("audit.versions.chemin")}</th>
              <th scope="col">{t("audit.versions.nature")}</th>
              <th scope="col">{t("audit.versions.avant")}</th>
              <th scope="col">{t("audit.versions.apres")}</th>
            </tr>
          </thead>
          <tbody>
            {version.ecarts.map((ecart) => (
              <tr key={ecart.chemin}>
                <td>{ecart.chemin}</td>
                <td>{t(`audit.versions.natures.${ecart.nature}`)}</td>
                <td>{ecart.avant ?? "—"}</td>
                <td>{ecart.apres ?? "—"}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </section>
  );
}

/** Toutes les versions d'un objet configuré et leurs écarts (MT-05, CA-3) : aucune version antérieure n'est perdue. */
export function ModaleVersions({ entree, onFermer }: { readonly entree: EntreeJournal; readonly onFermer: () => void }) {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const versions = useVersions(familleDe(entree.domaine), entree.objet, page);
  return (
    <ModaleDialogue titre={t("audit.versions.titre", { objet: entree.objet })} onFermer={onFermer}>
      {versions.isError && <AlerteErreur erreur={versions.error} />}
      {versions.isPending && <p role="status">{t("commun.chargement")}</p>}
      {versions.data?.elements.map((version) => <Version key={version.entree.rang} version={version} />)}
      {versions.data !== undefined && versions.data.totalPages > 1
        && <Pagination page={versions.data.page} totalPages={versions.data.totalPages} onChanger={setPage} />}
    </ModaleDialogue>
  );
}
