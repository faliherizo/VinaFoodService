import { useId, useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useDemande, useTransitionDemande, type Transition } from "../../application/cas-utilisation/useControlePrix";
import type { DetailDemande } from "../../domaine/modele/ControlePrix";
import { actionsDe } from "../../domaine/regle/controlePrix";
import { codeDuChamp, ErreurDeChamp, ErreursRestantes } from "../composant/ErreurDeChamp";
import { FacteursLigne } from "../composant/FacteursLigne";
import { PiecesJointesDemande } from "../composant/PiecesJointesDemande";
import { useFormatDevise } from "../composant/useFormatsControle";

interface Proprietes {
  readonly demandeId: string;
  readonly peutSaisir: boolean;
  readonly peutEmettre: boolean;
  /** Transition réussie : la page l'annonce. */
  readonly onTerminee: (numero: string, acte: Transition["acte"]) => void;
  readonly onFermer: () => void;
}

/** En-tête, motif, lignes avec leurs facteurs figés et actes datés d'une demande. */
function Resume({ detail }: { readonly detail: DetailDemande }) {
  const { t, i18n } = useTranslation();
  const devise = useFormatDevise();
  const moment = new Intl.DateTimeFormat(i18n.language, { dateStyle: "long", timeStyle: "short" });
  const { demande, actes } = detail;
  const reponse = actes.reponse?.canal === "PORTAIL_FOURNISSEUR" ? "reponsePortail" : "reponse";
  const dates = ([["preparation", actes.preparation], ["emission", actes.emission], [reponse, actes.reponse], ["reglement", actes.reglement]] as const)
    .flatMap(([cle, acte]) => (acte === null ? [] : [{ cle, acte }]));
  return (
    <>
      <dl className="resume-demande">
        <dt>{t("controlePrix.detail.nature")}</dt><dd>{t(`controlePrix.nature.${demande.nature}`)}</dd>
        <dt>{t("controlePrix.detail.fournisseur")}</dt><dd>{demande.fournisseurNom}</dd>
        <dt>{t("controlePrix.detail.facture")}</dt><dd>{demande.factureNumero}</dd>
        <dt>{t("controlePrix.detail.montant")}</dt><dd>{devise(demande.montant, demande.devise)}</dd>
        <dt>{t("controlePrix.detail.etat")}</dt><dd>{t(`controlePrix.etat.${demande.etat}`)}</dd>
        <dt>{t("controlePrix.detail.motif")}</dt><dd>{detail.motif}</dd>
        {actes.reponse?.motifRefus != null && <><dt>{t("controlePrix.detail.motifRefus")}</dt><dd>{actes.reponse.motifRefus}</dd></>}
        {actes.reponse?.montantAccepte != null && (
          <><dt>{t("controlePrix.detail.montantAccepte")}</dt><dd>{devise(actes.reponse.montantAccepte, demande.devise)}</dd></>
        )}
      </dl>
      {detail.lignes.map((ligne) => (
        <section key={ligne.denreeId} aria-label={ligne.designation}>
          <h3>{`${ligne.designation} — ${devise(ligne.montant, demande.devise)}`}</h3>
          <FacteursLigne facteurs={ligne.facteurs} devise={demande.devise} />
        </section>
      ))}
      <ul className="actes-demande">
        {dates.map(({ cle, acte }) => <li key={cle}>{t(`controlePrix.acte.${cle}`, { par: acte.par, le: moment.format(new Date(acte.le)) })}</li>)}
      </ul>
    </>
  );
}

/** Montant accepté d'une acceptation partielle : facultatif, seul l'écart est contrepassé au budget (ADR 0209). */
function ChampMontantAccepte({ valeur, code, onSaisir }: { readonly valeur: string; readonly code: string | undefined;
  readonly onSaisir: (valeur: string) => void }) {
  const { t } = useTranslation();
  const id = useId();
  return (
    <div className="champ">
      <label htmlFor={id}>{t("controlePrix.reponse.montantAccepte")}</label>
      <input id={id} type="text" inputMode="decimal" value={valeur} onChange={(evenement) => onSaisir(evenement.currentTarget.value)}
        aria-invalid={code !== undefined} aria-describedby={code === undefined ? `${id}-aide` : `${id}-aide ${id}-erreur`} />
      <p id={`${id}-aide`} className="aide">{t("controlePrix.reponse.aideMontantAccepte")}</p>
      <ErreurDeChamp id={`${id}-erreur`} code={code} />
    </div>
  );
}

/** Réponse du fournisseur consignée : acceptée, en entier ou en partie, ou refusée avec son motif. */
function FormulaireReponse({ detail, onTerminee }: { readonly detail: DetailDemande; readonly onTerminee: Proprietes["onTerminee"] }) {
  const { t } = useTranslation();
  const id = useId();
  const transition = useTransitionDemande();
  const [motif, setMotif] = useState("");
  const [montantAccepte, setMontantAccepte] = useState("");
  const code = codeDuChamp(transition.error, "motif");
  const partielle = montantAccepte.trim() === "" ? {} : { montantAccepte };
  const repondre = (acceptee: boolean) => transition.mutate({ id: detail.demande.id, version: detail.demande.version,
    transition: { acte: "repondre", reponse: acceptee ? { acceptee, motif, ...partielle } : { acceptee, motif } } },
  { onSuccess: () => onTerminee(detail.demande.numero, "repondre") });
  return (
    <fieldset className="reponse-fournisseur">
      <legend>{t("controlePrix.reponse.titre")}</legend>
      <ChampMontantAccepte valeur={montantAccepte} code={codeDuChamp(transition.error, "montantAccepte")} onSaisir={setMontantAccepte} />
      <div className="champ">
        <label htmlFor={id}>{t("controlePrix.reponse.motif")}</label>
        <textarea id={id} rows={2} maxLength={500} value={motif} onChange={(evenement) => setMotif(evenement.currentTarget.value)}
          aria-invalid={code !== undefined} aria-describedby={code === undefined ? `${id}-aide` : `${id}-aide ${id}-erreur`} />
        <p id={`${id}-aide`} className="aide">{t("controlePrix.reponse.aideMotif")}</p>
        <ErreurDeChamp id={`${id}-erreur`} code={code} />
      </div>
      <ErreursRestantes erreur={transition.error} champs={(champ) => champ === "motif" || champ === "montantAccepte"} />
      <div className="actions">
        <button type="button" disabled={transition.isPending} onClick={() => repondre(true)}>{t("controlePrix.reponse.acceptee")}</button>
        <button type="button" className="bouton-danger" disabled={transition.isPending} onClick={() => repondre(false)}>
          {t("controlePrix.reponse.refusee")}
        </button>
      </div>
    </fieldset>
  );
}

/** Émission et règlement, sur la version lue ; l'émission au-delà du seuil exige une autre personne que la préparatrice. */
function ActionsSimples({ detail, emettre, regler, onTerminee }: { readonly detail: DetailDemande; readonly emettre: boolean;
  readonly regler: boolean; readonly onTerminee: Proprietes["onTerminee"] }) {
  const { t } = useTranslation();
  const transition = useTransitionDemande();
  const agir = (acte: "emettre" | "regler") => transition.mutate({ id: detail.demande.id, version: detail.demande.version,
    transition: { acte } }, { onSuccess: () => onTerminee(detail.demande.numero, acte) });
  if (!emettre && !regler) return null;
  return (
    <>
      <ErreursRestantes erreur={transition.error} champs={() => false} />
      <div className="actions">
        {emettre && <button type="button" disabled={transition.isPending} onClick={() => agir("emettre")}>{t("controlePrix.actions.emettre")}</button>}
        {regler && <button type="button" disabled={transition.isPending} onClick={() => agir("regler")}>{t("controlePrix.actions.regler")}</button>}
      </div>
    </>
  );
}

/** Détail d'une demande de crédit ou de charge et ses transitions permises. */
export function ModaleDemande({ demandeId, peutSaisir, peutEmettre, onTerminee, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const detail = useDemande(demandeId);
  const actions = detail.data === undefined ? null : actionsDe(detail.data.demande, peutSaisir, peutEmettre);
  return (
    <ModaleDialogue titre={t("controlePrix.detail.titre", { numero: detail.data?.demande.numero ?? "" })} onFermer={onFermer}>
      {detail.isPending && <p role="status">{t("commun.chargement")}</p>}
      {detail.isError && <AlerteErreur erreur={detail.error} />}
      {detail.data !== undefined && actions !== null && (
        <>
          <Resume detail={detail.data} />
          <PiecesJointesDemande demandeId={demandeId} etat={detail.data.demande.etat} peutSaisir={peutSaisir} />
          {actions.repondre && <FormulaireReponse detail={detail.data} onTerminee={onTerminee} />}
          <ActionsSimples detail={detail.data} emettre={actions.emettre} regler={actions.regler} onTerminee={onTerminee} />
        </>
      )}
    </ModaleDialogue>
  );
}
