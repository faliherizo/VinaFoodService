import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useArchives } from "../../application/cas-utilisation/useRetention";
import type { DocumentArchive } from "../../domaine/modele/Retention";
import { CATEGORIES_RETENTION } from "../../domaine/regle/categoriesRetention";
import { ModaleArchive } from "../modale/ModaleArchive";

/** Documents archivés : famille et catégorie, date de référence, moment de l'archivage, consultation du contenu. */
function TableauArchives({ documents, onConsulter }: { readonly documents: readonly DocumentArchive[];
  readonly onConsulter: (document: DocumentArchive) => void }) {
  const { t, i18n } = useTranslation();
  const jour = new Intl.DateTimeFormat(i18n.language, { dateStyle: "short" });
  return (
    <table>
      <caption>{t("retention.archive.tableau")}</caption>
      <thead>
        <tr>
          <th scope="col">{t("retention.registre.categorie")}</th>
          <th scope="col">{t("retention.archive.referenceLe")}</th>
          <th scope="col">{t("retention.archive.archiveLe")}</th>
          <th scope="col">{t("retention.disposition.actions")}</th>
        </tr>
      </thead>
      <tbody>
        {documents.map((document) => (
          <tr key={document.id}>
            <td>{t("retention.categorieDeFamille", { categorie: t(`retention.categorie.${document.categorie}`),
              famille: t(`retention.famille.${document.famille}`) })}</td>
            <td>{jour.format(new Date(document.referenceLe))}</td>
            <td>{jour.format(new Date(document.archiveLe))}</td>
            <td>
              <button type="button" onClick={() => { onConsulter(document); }}
                aria-label={t("retention.archive.consulterDu", { date: jour.format(new Date(document.referenceLe)) })}>
                {t("retention.archive.consulter")}
              </button>
            </td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

/** Archive du tenant (MT-08 c, UI-64, ADR 0031) : données échues sorties des écrans courants, consultables par une permission distincte. */
export function PageArchives() {
  const { t } = useTranslation();
  const [categorie, setCategorie] = useState("");
  const [page, setPage] = useState(1);
  const [consulte, setConsulte] = useState<DocumentArchive | null>(null);
  const archives = useArchives(categorie, page);
  const filtrer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    setCategorie(valeurDuChamp(new FormData(evenement.currentTarget), "categorie"));
    setPage(1);
  };
  return (
    <main>
      <h1>{t("retention.archive.titre")}</h1>
      <p>{t("retention.archive.explication")}</p>
      <form onSubmit={filtrer} noValidate aria-label={t("retention.archive.filtre")}>
        <ChampSelection libelle={t("retention.registre.categorie")} nom="categorie" optionVide={t("retention.archive.toutes")} erreur={null}
          options={CATEGORIES_RETENTION.map((nom) => ({ valeur: nom, libelle: t(`retention.categorie.${nom}`) }))} />
        <button type="submit">{t("retention.archive.afficher")}</button>
      </form>
      {archives.isPending && <p role="status">{t("commun.chargement")}</p>}
      {archives.isError && <AlerteErreur erreur={archives.error} />}
      {archives.data?.total === 0 && <p>{t("retention.archive.aucun")}</p>}
      {archives.data !== undefined && archives.data.total > 0 && (
        <>
          <TableauArchives documents={archives.data.elements} onConsulter={setConsulte} />
          <Pagination page={archives.data.page} totalPages={archives.data.totalPages} onChanger={setPage} />
        </>
      )}
      {consulte !== null && <ModaleArchive document={consulte} onFermer={() => { setConsulte(null); }} />}
    </main>
  );
}
