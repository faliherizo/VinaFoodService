import { useId, useState, type Ref } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import {
  useDeciderDemande, useDemande, useEstimerProposition, useServirDemande,
} from "../../application/cas-utilisation/useTraiteur";
import type {
  CoutEstime, CoutService, Decision, DetailDemande, LignePropositionSaisie, ReferencesTraiteur,
} from "../../domaine/modele/Traiteur";
import {
  decisionsPermises, instantLisible, libelleReference, momentLisible, montantLisible, peutServir,
} from "../../domaine/regle/traiteur";
import { EditeurProposition } from "./EditeurProposition";

interface Proprietes {
  readonly demandeId: string;
  readonly references: ReferencesTraiteur;
  readonly peutExaminer: boolean;
  /** Annonce d'une décision ou d'un service, lue par la page. */
  readonly onAnnonce: (annonce: string) => void;
  /** Ouvre le refus avec un motif (modale de la page) ; la commande reprend le focus à sa fermeture. */
  readonly onRefuser: (demandeId: string, commande: HTMLElement) => void;
  readonly onFermer: () => void;
  /** Zone qui reprend le focus quand la commande d'origine a disparu (ex. après un refus). */
  readonly zone?: Ref<HTMLElement>;
}

function Cout({ cout }: { readonly cout: CoutEstime }) {
  const { t, i18n } = useTranslation();
  if (cout.montant === null) return <p>{t("traiteur.cout.nonVisible")}</p>;
  const montant = montantLisible(cout.montant, i18n.language);
  return <p>{t(cout.estPartiel ? "traiteur.cout.partiel" : "traiteur.cout.estime", { montant })}</p>;
}

/** Montants du coût de revient, visibles avec la permission de lire les coûts du site. */
function MontantsService({ cout }: { readonly cout: CoutService }) {
  const { t, i18n } = useTranslation();
  if (cout.montant === null || cout.valeurSorties === null || cout.forfaitParPersonne === null || cout.personnes === null) {
    return <p>{t("traiteur.coutService.nonVisible")}</p>;
  }
  return (
    <dl className="cout-service">
      <dt>{t("traiteur.coutService.sorties")}</dt>
      <dd>{montantLisible(cout.valeurSorties, i18n.language)}</dd>
      <dt>{t("traiteur.coutService.forfait")}</dt>
      <dd>{t("traiteur.coutService.forfaitDetail", { montant: montantLisible(cout.forfaitParPersonne, i18n.language),
        personnes: cout.personnes })}</dd>
      <dt>{t("traiteur.coutService.total")}</dt>
      <dd>{montantLisible(cout.montant, i18n.language)}</dd>
    </dl>
  );
}

/** Coût de revient établi au service et référence de son imputation au budget du site (ADR 0176) ; rien avant le service. */
function CoutDuService({ cout }: { readonly cout: CoutService | null }) {
  const { t, i18n } = useTranslation();
  if (cout === null) return null;
  return (
    <section aria-labelledby="titre-cout-service">
      <h3 id="titre-cout-service">{t("traiteur.coutService.titre")}</h3>
      <MontantsService cout={cout} />
      <p>{cout.montant === 0 ? t("traiteur.coutService.nul", { reference: cout.reference })
        : t(`traiteur.coutService.categorie.${cout.categorie}`, { reference: cout.reference })}</p>
      <p>{t("traiteur.coutService.etabliLe", { instant: instantLisible(cout.etabliLe, i18n.language) })}</p>
    </section>
  );
}

function PropositionRetenue({ detail, references }: { readonly detail: DetailDemande; readonly references: ReferencesTraiteur }) {
  const { t, i18n } = useTranslation();
  if (detail.proposition.length === 0) return null;
  return (
    <section aria-labelledby="titre-proposition-retenue">
      <h3 id="titre-proposition-retenue">{t("traiteur.proposition.retenue")}</h3>
      <ul>
        {detail.proposition.map((ligne) => (
          <li key={`${ligne.nature}-${ligne.objetId}`}>{t("traiteur.proposition.ligne", { nom: ligne.nom, quantite: ligne.quantite,
            unite: ligne.uniteId === null ? t("traiteur.proposition.portions")
              : libelleReference(references.unites, ligne.uniteId, i18n.language) })}</li>
        ))}
      </ul>
      {detail.coutEstime !== null && <Cout cout={detail.coutEstime} />}
    </section>
  );
}

/** Message au résident, relié à son erreur éventuelle (`message`). */
function ChampMessage({ message, erreur, onMessage }: { readonly message: string; readonly erreur: unknown;
  readonly onMessage: (message: string) => void }) {
  const { t } = useTranslation();
  const id = useId();
  const code = erreur instanceof ErreurApi ? erreur.erreurDuChamp("message") : undefined;
  return (
    <div className="champ">
      <label htmlFor={id}>{t("traiteur.decision.message")}</label>
      <p id={`${id}-aide`}>{t("traiteur.decision.aideMessage")}</p>
      <textarea id={id} value={message} aria-invalid={code !== undefined}
        aria-describedby={code === undefined ? `${id}-aide` : `${id}-aide ${id}-erreur`}
        onChange={(evenement) => { onMessage(evenement.target.value); }} />
      {code !== undefined && <p id={`${id}-erreur`} className="erreur-champ">{t(`commun.erreur.${code}`)}</p>}
    </div>
  );
}

/** Proposition modifiable et son coût estimé au site et à la date de la demande, sans rien enregistrer. */
function PropositionAEstimer({ detail, references, lignes, erreur, onLignes }: { readonly detail: DetailDemande;
  readonly references: ReferencesTraiteur; readonly lignes: readonly LignePropositionSaisie[]; readonly erreur: unknown;
  readonly onLignes: (lignes: readonly LignePropositionSaisie[]) => void }) {
  const { t } = useTranslation();
  const estimation = useEstimerProposition();
  return (
    <>
      <EditeurProposition lignes={lignes} onLignes={(suivantes) => { onLignes(suivantes); estimation.reset(); }}
        unites={references.unites} personnes={detail.personnes} erreur={erreur} />
      <div className="actions">
        <button type="button" disabled={lignes.length === 0 || estimation.isPending}
          onClick={() => { estimation.mutate({ siteId: detail.siteId, date: detail.date, proposition: lignes }); }}>
          {t("traiteur.cout.estimer")}
        </button>
      </div>
      <div aria-live="polite">{estimation.isSuccess && <Cout cout={estimation.data} />}</div>
      {estimation.isError && <AlerteErreur erreur={estimation.error} />}
    </>
  );
}

/** Décision du chef : proposition, coût estimé, message au résident ; accepter, demander une précision, refuser avec un motif. */
function Examen({ detail, references, onAnnonce, onRefuser }: { readonly detail: DetailDemande; readonly references: ReferencesTraiteur;
  readonly onAnnonce: (annonce: string) => void; readonly onRefuser: (commande: HTMLElement) => void }) {
  const { t } = useTranslation();
  const [lignes, setLignes] = useState<readonly LignePropositionSaisie[]>(detail.proposition.map((ligne) => ({ ...ligne,
    quantite: String(ligne.quantite) })));
  const [message, setMessage] = useState("");
  const decision = useDeciderDemande();
  const permises = decisionsPermises(detail.etat);
  const decider = (choix: Decision) => {
    decision.mutate({ demandeId: detail.id, decision: choix, message, proposition: lignes },
      { onSuccess: () => { onAnnonce(t(`traiteur.decision.annonce.${choix}`)); } });
  };
  const estSoumise = permises.includes("ACCEPTER");
  return (
    <div className="examen-demande">
      {estSoumise && (
        <>
          <PropositionAEstimer detail={detail} references={references} lignes={lignes} erreur={decision.error} onLignes={setLignes} />
          <ChampMessage message={message} erreur={decision.error} onMessage={setMessage} />
        </>
      )}
      {decision.isError && <AlerteErreur erreur={decision.error} />}
      <div className="actions">
        {estSoumise && (
          <>
            <button type="button" className="principal" disabled={decision.isPending} onClick={() => { decider("ACCEPTER"); }}>
              {t("traiteur.decision.accepter")}
            </button>
            <button type="button" disabled={decision.isPending} onClick={() => { decider("DEMANDER_PRECISION"); }}>
              {t("traiteur.decision.preciser")}
            </button>
          </>
        )}
        <button type="button" className="destructeur" onClick={(evenement) => { onRefuser(evenement.currentTarget); }}>
          {t("traiteur.decision.refuser")}
        </button>
      </div>
    </div>
  );
}

function Service({ detail, onAnnonce }: { readonly detail: DetailDemande; readonly onAnnonce: (annonce: string) => void }) {
  const { t } = useTranslation();
  const service = useServirDemande();
  return (
    <>
      {service.isError && <AlerteErreur erreur={service.error} />}
      <p>{t("traiteur.service.explication")}</p>
      <div className="actions">
        <button type="button" className="principal" disabled={service.isPending}
          onClick={() => { service.mutate(detail.id, { onSuccess: () => { onAnnonce(t("traiteur.service.annonce")); } }); }}>
          {t("traiteur.service.servir")}
        </button>
      </div>
    </>
  );
}

interface ProprietesContenu {
  readonly detail: DetailDemande;
  readonly references: ReferencesTraiteur;
  readonly peutExaminer: boolean;
  readonly onAnnonce: (annonce: string) => void;
  readonly onRefuser: (demandeId: string, commande: HTMLElement) => void;
}

function Contenu({ detail, references, peutExaminer, onAnnonce, onRefuser }: ProprietesContenu) {
  const { t, i18n } = useTranslation();
  const type = libelleReference(references.typesTraiteur, detail.typeTraiteurId, i18n.language);
  const enExamen = peutExaminer && decisionsPermises(detail.etat).length > 0;
  return (
    <>
      <h2>{t("traiteur.carte.objet", { type, personnes: detail.personnes })}</h2>
      <p>{t("traiteur.detail.demandeur", { demandeur: detail.demandeur ?? t("traiteur.examen.demandeurInconnu"),
        instant: instantLisible(detail.demandeeLe, i18n.language) })}</p>
      <p>{t("traiteur.detail.moment", { moment: momentLisible(detail.date, detail.heure, i18n.language), lieu: detail.lieu })}</p>
      <p>{t("traiteur.detail.restrictions", { restrictions: detail.restrictions ?? t("traiteur.detail.aucune") })}</p>
      {detail.remarques !== null && <p>{t("traiteur.detail.remarques", { remarques: detail.remarques })}</p>}
      <p><span className="pastille">{t(`traiteur.etat.${detail.etat}`)}</span></p>
      <p>{t(detail.avisCourriel ? "traiteur.detail.avisOui" : "traiteur.detail.avisNon")}</p>
      {detail.message !== null && <p>{t(`traiteur.carte.message.${detail.etat}`, { message: detail.message })}</p>}
      {enExamen ? <Examen key={detail.id} detail={detail} references={references} onAnnonce={onAnnonce}
        onRefuser={(commande) => { onRefuser(detail.id, commande); }} />
        : <PropositionRetenue detail={detail} references={references} />}
      {peutExaminer && peutServir(detail.etat) && <Service detail={detail} onAnnonce={onAnnonce} />}
      <CoutDuService cout={detail.coutService} />
      <details className="historique-demande">
        <summary>{t("traiteur.detail.historique")}</summary>
        <ol>
          {detail.historique.map((etape) => (
            <li key={`${etape.etat}-${etape.le}`}>
              {t("traiteur.detail.etape", { etat: t(`traiteur.etat.${etape.etat}`), instant: instantLisible(etape.le, i18n.language) })}
              {etape.message !== null && ` — ${etape.message}`}
            </li>
          ))}
        </ol>
      </details>
    </>
  );
}

/** Carte de détail de la maquette 20 (examen, portable) ; à 390 px, elle occupe toute la largeur sous le tableau. */
export function DetailDemandeTraiteur({ demandeId, references, peutExaminer, onAnnonce, onRefuser, onFermer, zone }: Proprietes) {
  const { t } = useTranslation();
  const detail = useDemande(demandeId);
  return (
    <section ref={zone} tabIndex={-1} aria-label={t("traiteur.detail.titre")} className="detail-demande">
      {detail.isPending && <p role="status">{t("commun.chargement")}</p>}
      {detail.isError && <AlerteErreur erreur={detail.error} />}
      {detail.isSuccess && (
        <Contenu detail={detail.data} references={references} peutExaminer={peutExaminer} onAnnonce={onAnnonce} onRefuser={onRefuser} />
      )}
      <div className="actions">
        <button type="button" onClick={onFermer}>{t("traiteur.detail.fermer")}</button>
      </div>
    </section>
  );
}
