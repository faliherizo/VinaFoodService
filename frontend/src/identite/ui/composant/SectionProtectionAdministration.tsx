import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useProtectionAdministration } from "../../application/cas-utilisation/useFederation";
import type { ProtectionAdministration } from "../../domaine/modele/Federation";

interface Proprietes {
  /** Absent sans `identite.administrer` : la modification n'est pas proposée. */
  readonly onModifier?: ((protection: ProtectionAdministration) => void) | undefined;
}

/**
 * Second facteur des fonctions d'administration (VF-26, ENF-10, ADR 0111) : exigé, une session sans preuve de second facteur perd
 * ses permissions « administrer » et garde les autres. La preuve attendue du fournisseur fédéré est une donnée du tenant.
 */
export function SectionProtectionAdministration({ onModifier }: Proprietes) {
  const { t } = useTranslation();
  const protection = useProtectionAdministration();
  const lue = protection.data;
  return (
    <section aria-labelledby="titre-protection-administration">
      <h2 id="titre-protection-administration">{t("federation.protection.titre")}</h2>
      <p>{t("federation.protection.explication")}</p>
      {protection.isPending && <p role="status">{t("commun.chargement")}</p>}
      {protection.isError && <AlerteErreur erreur={protection.error} />}
      {lue !== undefined && (
        <>
          <dl className="proprietes">
            <dt>{t("federation.protection.etat")}</dt>
            <dd>{t(lue.secondFacteurExige ? "federation.protection.exige" : "federation.protection.nonExige")}</dd>
            <dt>{t("federation.protection.preuve")}</dt>
            <dd><code>{lue.preuve}</code></dd>
          </dl>
          {onModifier !== undefined && (
            <button type="button" onClick={() => { onModifier(lue); }}>{t("federation.protection.modifier")}</button>
          )}
        </>
      )}
    </section>
  );
}
