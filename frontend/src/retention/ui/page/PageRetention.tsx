import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useDureesRetention } from "../../application/cas-utilisation/useRetention";
import { DureesConservation } from "../composant/DureesConservation";
import { SectionRegistre } from "../composant/RegistrePurges";
import { SectionDispositions, type ConfirmationDisposition } from "../composant/SectionDispositions";
import { ModaleConfirmationDisposition } from "../modale/ModaleConfirmationDisposition";

/**
 * Conservation par catégorie (MT-08 b et c, UI-47, UI-64) : durées active et d'archivage par famille, dispositions approuvées, puis
 * registre des opérations paginé.
 */
export function PageRetention() {
  const { t } = useTranslation();
  const durees = useDureesRetention();
  const [confirmation, setConfirmation] = useState<ConfirmationDisposition | null>(null);
  return (
    <main>
      <h1>{t("retention.titre")}</h1>
      <p>{t("retention.explication")}</p>
      {durees.isPending && <p role="status">{t("commun.chargement")}</p>}
      {durees.isError && <AlerteErreur erreur={durees.error} />}
      {durees.data !== undefined && (
        <>
          <DureesConservation fixees={durees.data} />
          <SectionDispositions categories={durees.data.categories} onConfirmer={setConfirmation} />
        </>
      )}
      <SectionRegistre />
      {confirmation !== null && <ModaleConfirmationDisposition confirmation={confirmation} onFermer={() => { setConfirmation(null); }} />}
    </main>
  );
}
