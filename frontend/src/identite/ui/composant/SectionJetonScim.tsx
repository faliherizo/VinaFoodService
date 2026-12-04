import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useJetonScim } from "../../application/cas-utilisation/useFederation";
import type { EtatJetonScim } from "../../domaine/modele/Federation";

interface ProprietesActions {
  /** Absents sans `identite.administrer` : émission et révocation ne sont pas proposées. */
  readonly onEmettre?: ((renouvellement: boolean) => void) | undefined;
  readonly onRevoquer?: (() => void) | undefined;
}

/** État lisible du jeton : seule sa date d'émission est connue, jamais sa valeur. */
function EtatJeton({ etat }: { readonly etat: EtatJetonScim }) {
  const { t, i18n } = useTranslation();
  return etat.actif && etat.emisLe !== null
    ? t("federation.scim.emisLe", { date: new Date(etat.emisLe).toLocaleString(i18n.language) })
    : t("federation.scim.aucun");
}

function ActionsJeton({ etat, onEmettre, onRevoquer }: ProprietesActions & { readonly etat: EtatJetonScim }) {
  const { t } = useTranslation();
  if (onEmettre === undefined && onRevoquer === undefined) return null;
  return (
    <div className="actions">
      {onEmettre !== undefined && (
        <button type="button" className="principal" onClick={() => { onEmettre(etat.actif); }}>
          {t(etat.actif ? "federation.scim.renouveler" : "federation.scim.emettre")}
        </button>
      )}
      {onRevoquer !== undefined && etat.actif && <button type="button" onClick={onRevoquer}>{t("federation.scim.revoquer")}</button>}
    </div>
  );
}

/**
 * Jeton SCIM du tenant (VF-26, ENF-08, ADR 0111) : l'application d'entreprise du client (Entra) s'en sert pour créer, modifier et
 * désactiver les comptes et pousser les groupes. Son état seulement : le jeton n'est montré qu'à son émission.
 */
export function SectionJetonScim({ onEmettre, onRevoquer }: ProprietesActions) {
  const { t } = useTranslation();
  const jeton = useJetonScim();
  const etat = jeton.data;
  return (
    <section aria-labelledby="titre-jeton-scim">
      <h2 id="titre-jeton-scim">{t("federation.scim.titre")}</h2>
      <p>{t("federation.scim.explication")}</p>
      <dl className="proprietes">
        <dt>{t("federation.scim.adresse")}</dt>
        <dd><code>{`${window.location.origin}/scim/v2`}</code></dd>
        <dt>{t("federation.scim.etat")}</dt>
        <dd>
          {jeton.isPending && <span role="status">{t("commun.chargement")}</span>}
          {etat !== undefined && <EtatJeton etat={etat} />}
        </dd>
      </dl>
      {jeton.isError && <AlerteErreur erreur={jeton.error} />}
      {etat !== undefined && <ActionsJeton etat={etat} onEmettre={onEmettre} onRevoquer={onRevoquer} />}
    </section>
  );
}
