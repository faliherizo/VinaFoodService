import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import type { Destruction, Locataire } from "../../domaine/modele/Locataire";
import { AttestationDestruction } from "./AttestationDestruction";

interface Proprietes {
  readonly locataire: Locataire;
  readonly destruction: Destruction | null;
  readonly erreur: unknown;
  readonly onDemander: () => void;
  readonly onApprouver: () => void;
}

/** Aucune demande : la marche à suivre selon le statut. */
function SansDemande({ locataire, onDemander }: Pick<Proprietes, "locataire" | "onDemander">) {
  const { t } = useTranslation();
  if (locataire.statut === "ACTIF") return <p>{t("plateforme.destruction.suspendreDabord")}</p>;
  return (
    <>
      <p>{t("plateforme.destruction.aucune")}</p>
      <button type="button" onClick={onDemander}>{t("plateforme.destruction.demander")}</button>
    </>
  );
}

/** Demande en attente d'approbation, ou attestation de la destruction exécutée. */
function Demande({ destruction, onApprouver }: { readonly destruction: Destruction; readonly onApprouver: () => void }) {
  const { t } = useTranslation();
  return (
    <>
      <p>{t("plateforme.destruction.demandee", { demandeur: destruction.demandeur, motif: destruction.motif })}</p>
      {destruction.attestation === null
        ? <button type="button" className="principal" onClick={onApprouver}>{t("plateforme.destruction.approuver")}</button>
        : <AttestationDestruction attestation={destruction.attestation} />}
    </>
  );
}

/** Destruction attestée (MT-01 bis, règle 5 ; MT-09 b) : demande, approbation par une autre personne, attestation. */
export function SectionDestruction({ locataire, destruction, erreur, onDemander, onApprouver }: Proprietes) {
  const { t } = useTranslation();
  return (
    <section aria-labelledby="titre-destruction">
      <h2 id="titre-destruction">{t("plateforme.destruction.titre")}</h2>
      {erreur !== null && <AlerteErreur erreur={erreur} />}
      {destruction === null
        ? <SansDemande locataire={locataire} onDemander={onDemander} />
        : <Demande destruction={destruction} onApprouver={onApprouver} />}
    </section>
  );
}
