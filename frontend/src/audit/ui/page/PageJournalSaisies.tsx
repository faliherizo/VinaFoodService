import { useSearchParams } from "react-router";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useSaisies } from "../../application/cas-utilisation/useLecturesAudit";
import type { CriteresSaisies } from "../../domaine/modele/Saisies";
import { criteresSaisies, SAISIES_PAR_PAGE, versAdresseSaisies } from "../../domaine/regle/saisies";
import { FiltresSaisies } from "../composant/FiltresSaisies";
import { TableauSaisies } from "../composant/TableauSaisies";

/**
 * Journal des saisies (VF-31 ; EF-62, maquette 24, onglet « Journal d'audit ») : qui a saisi quoi, quand, sur les sites de la
 * portée ; filtres dans l'adresse (l'historique d'une donnée s'ouvre depuis une anomalie), pagination côté serveur.
 */
export function PageJournalSaisies() {
  const { t } = useTranslation();
  const [adresse, setAdresse] = useSearchParams();
  const { criteres, page } = criteresSaisies((nom) => adresse.get(nom));
  const saisies = useSaisies(criteres, page, SAISIES_PAR_PAGE);
  const naviguer = (suivants: CriteresSaisies, suivante: number) => { setAdresse(new URLSearchParams(versAdresseSaisies(suivants, suivante))); };
  const donnees = saisies.data;
  return (
    <main aria-busy={saisies.isPending || saisies.isPlaceholderData}>
      <h1>{t("audit.saisies.titre")}</h1>
      <p>{t("audit.saisies.explication")}</p>
      <FiltresSaisies criteres={criteres} erreur={saisies.error} onFiltrer={(suivants) => { naviguer(suivants, 1); }} />
      {saisies.isPending && <p role="status">{t("commun.chargement")}</p>}
      {saisies.isError && <AlerteErreur erreur={saisies.error} />}
      {donnees !== undefined && (
        <>
          <p role="status" aria-live="polite">{t("audit.saisies.total", { count: donnees.total })}</p>
          {donnees.elements.length > 0 && (
            <>
              <TableauSaisies traces={donnees.elements} />
              <Pagination page={donnees.page} totalPages={donnees.totalPages} onChanger={(suivante) => { naviguer(criteres, suivante); }} />
            </>
          )}
        </>
      )}
    </main>
  );
}
