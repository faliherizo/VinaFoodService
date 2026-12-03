import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useContenuArchive } from "../../application/cas-utilisation/useRetention";
import type { DocumentArchive } from "../../domaine/modele/Retention";
import { contenuLisible } from "../../domaine/regle/categoriesRetention";

/** Contenu d'un document archivé, tel qu'archivé (lecture seule). */
export function ModaleArchive({ document, onFermer }: { readonly document: DocumentArchive; readonly onFermer: () => void }) {
  const { t } = useTranslation();
  const contenu = useContenuArchive(document.id);
  return (
    <ModaleDialogue titre={t("retention.archive.document", { categorie: t(`retention.categorie.${document.categorie}`) })} onFermer={onFermer}>
      {contenu.isPending && <p role="status">{t("commun.chargement")}</p>}
      {contenu.isError && <AlerteErreur erreur={contenu.error} />}
      {contenu.data !== undefined && (
        <textarea className="contenu-archive" readOnly rows={16} aria-label={t("retention.archive.contenu")}
          value={contenuLisible(contenu.data.contenu)} />
      )}
    </ModaleDialogue>
  );
}
