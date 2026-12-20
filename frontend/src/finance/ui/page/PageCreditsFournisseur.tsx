import { useId, useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useDemandes, useTransitionDemande } from "../../application/cas-utilisation/useControlePrix";
import { ETATS_DEMANDE, type Demande, type EtatDemande } from "../../domaine/modele/ControlePrix";
import { codeDuChamp, ErreurDeChamp, ErreursRestantes } from "../composant/ErreurDeChamp";
import { useFormatDevise } from "../composant/useFormatsControle";
import { ModaleDemande } from "../modale/ModaleDemande";

interface Modale {
  readonly nature: "refus" | "detail";
  readonly demande: Demande;
}

/** Motif du refus, exigé : l'aide reste annoncée, l'erreur s'y ajoute. */
function ChampMotif({ motif, code, onSaisir }: { readonly motif: string; readonly code: string | undefined;
  readonly onSaisir: (valeur: string) => void }) {
  const { t } = useTranslation();
  const id = useId();
  return (
    <div className="champ">
      <label htmlFor={id}>{t("creditsFournisseur.refus.motif")}</label>
      <p id={`${id}-aide`} className="aide">{t("creditsFournisseur.refus.aide")}</p>
      <textarea id={id} rows={3} maxLength={500} required value={motif} onChange={(evenement) => onSaisir(evenement.currentTarget.value)}
        aria-invalid={code !== undefined} aria-describedby={code === undefined ? `${id}-aide` : `${id}-aide ${id}-erreur`} />
      <ErreurDeChamp id={`${id}-erreur`} code={code} />
    </div>
  );
}

/** Refus d'une demande émise : le motif est exigé, la réponse part sur la version lue. */
function ModaleRefus({ demande, onRefusee, onFermer }: { readonly demande: Demande; readonly onRefusee: () => void;
  readonly onFermer: () => void }) {
  const { t } = useTranslation();
  const transition = useTransitionDemande();
  const [motif, setMotif] = useState("");
  const [estVide, setEstVide] = useState(false);
  const code = estVide ? "finance.demande.motif-invalide" : codeDuChamp(transition.error, "motif");
  const refuser = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    if (motif.trim() === "") {
      setEstVide(true);
      return;
    }
    setEstVide(false);
    transition.mutate({ id: demande.id, version: demande.version, transition: { acte: "repondre", reponse: { acceptee: false, motif } } },
      { onSuccess: onRefusee });
  };
  return (
    <ModaleDialogue titre={t("creditsFournisseur.refus.titre", { numero: demande.numero })} onFermer={onFermer}>
      <form onSubmit={refuser} noValidate>
        <ChampMotif motif={motif} code={code} onSaisir={(valeur) => {
          setMotif(valeur);
          setEstVide(false);
        }} />
        <ErreursRestantes erreur={transition.error} champs={(champ) => champ === "motif"} />
        <div className="actions">
          <button type="submit" className="bouton-danger" disabled={transition.isPending}>
            {t("creditsFournisseur.refus.confirmer", { numero: demande.numero })}
          </button>
        </div>
      </form>
    </ModaleDialogue>
  );
}

interface ProprietesTableau {
  readonly demandes: readonly Demande[];
  readonly enCours: boolean;
  readonly onAccepter: (demande: Demande) => void;
  readonly onOuvrir: (modale: Modale) => void;
}

/** Ouvrir toujours ; accepter ou refuser seulement une demande émise. */
function ActionsDemande({ demande, enCours, onAccepter, onOuvrir }: Omit<ProprietesTableau, "demandes"> & { readonly demande: Demande }) {
  const { t } = useTranslation();
  return (
    <div className="actions">
      <button type="button" onClick={() => onOuvrir({ nature: "detail", demande })}>
        {t("controlePrix.demandes.ouvrir", { numero: demande.numero })}
      </button>
      {demande.etat === "EMISE" && (
        <>
          <button type="button" disabled={enCours} onClick={() => onAccepter(demande)}>
            {t("creditsFournisseur.accepter", { numero: demande.numero })}
          </button>
          <button type="button" className="bouton-danger" onClick={() => onOuvrir({ nature: "refus", demande })}>
            {t("creditsFournisseur.refuser", { numero: demande.numero })}
          </button>
        </>
      )}
    </div>
  );
}

/** Demandes émises au fournisseur ; à 390 px, une carte par demande. Une demande émise s'accepte ou se refuse. */
function TableauCredits({ demandes, enCours, onAccepter, onOuvrir }: ProprietesTableau) {
  const { t } = useTranslation();
  const devise = useFormatDevise();
  const colonnes = { numero: t("controlePrix.demandes.colonne.numero"), nature: t("controlePrix.demandes.colonne.nature"),
    facture: t("controlePrix.demandes.colonne.facture"), montant: t("controlePrix.demandes.colonne.montant"),
    etat: t("controlePrix.demandes.colonne.etat"), actions: t("controlePrix.demandes.colonne.actions") };
  return (
    <table className="tableau-controle">
      <thead>
        <tr>{Object.entries(colonnes).map(([cle, libelle]) => <th key={cle} scope="col">{libelle}</th>)}</tr>
      </thead>
      <tbody>
        {demandes.map((demande) => (
          <tr key={demande.id}>
            <th scope="row" data-libelle={colonnes.numero}>{demande.numero}</th>
            <td data-libelle={colonnes.nature}>{t(`controlePrix.nature.${demande.nature}`)}</td>
            <td data-libelle={colonnes.facture}>{demande.factureNumero}</td>
            <td data-libelle={colonnes.montant} className="montant">{devise(demande.montant, demande.devise)}</td>
            <td data-libelle={colonnes.etat}>{t(`controlePrix.etat.${demande.etat}`)}</td>
            <td data-libelle={colonnes.actions}>
              <ActionsDemande demande={demande} enCours={enCours} onAccepter={onAccepter} onOuvrir={onOuvrir} />
            </td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

/** Filtre d'état : le brouillon n'est jamais montré au fournisseur. */
function FiltreEtat({ etat, onChoisir }: { readonly etat: EtatDemande | ""; readonly onChoisir: (valeur: EtatDemande | "") => void }) {
  const { t } = useTranslation();
  const id = useId();
  return (
    <div className="champ">
      <label htmlFor={id}>{t("controlePrix.demandes.filtreEtat")}</label>
      <select id={id} value={etat} onChange={(evenement) => onChoisir(evenement.currentTarget.value as EtatDemande | "")}>
        <option value="">{t("controlePrix.demandes.tousEtats")}</option>
        {ETATS_DEMANDE.filter((valeur) => valeur !== "BROUILLON")
          .map((valeur) => <option key={valeur} value={valeur}>{t(`controlePrix.etat.${valeur}`)}</option>)}
      </select>
    </div>
  );
}

/** Modale ouverte : le refus, ou le détail en lecture seule. */
function ModaleCredits({ modale, onRefusee, onFermer }: { readonly modale: Modale | null; readonly onRefusee: (numero: string) => void;
  readonly onFermer: () => void }) {
  if (modale === null) return null;
  if (modale.nature === "refus") {
    return <ModaleRefus demande={modale.demande} onRefusee={() => onRefusee(modale.demande.numero)} onFermer={onFermer} />;
  }
  return <ModaleDemande demandeId={modale.demande.id} peutSaisir={false} peutEmettre={false} onTerminee={onFermer} onFermer={onFermer} />;
}

/** Liste paginée des demandes, ou son état de chargement, d'erreur ou de vide. */
function ListeCredits({ etat, page, onPage, ...actions }: Omit<ProprietesTableau, "demandes"> & { readonly etat: EtatDemande | "";
  readonly page: number; readonly onPage: (page: number) => void }) {
  const { t } = useTranslation();
  const demandes = useDemandes(etat, page);
  if (demandes.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (demandes.isError) return <AlerteErreur erreur={demandes.error} />;
  if (demandes.data.elements.length === 0) return <p>{t("creditsFournisseur.vide")}</p>;
  return (
    <>
      <TableauCredits demandes={demandes.data.elements} {...actions} />
      <Pagination page={page} totalPages={demandes.data.totalPages} onChanger={onPage} />
    </>
  );
}

/**
 * Espace fournisseur — mes crédits et charges (VF-46, EF-43 ; ADR 0174 ; maquette 22) : le fournisseur rattaché lit les demandes émises
 * à son nom (la portée est résolue par le serveur) et répond lui-même ; un refus exige le motif.
 */
export function PageCreditsFournisseur() {
  const { t } = useTranslation();
  const [etat, setEtat] = useState<EtatDemande | "">("EMISE");
  const [page, setPage] = useState(1);
  const [modale, setModale] = useState<Modale | null>(null);
  const [annonce, setAnnonce] = useState("");
  const acceptation = useTransitionDemande();
  const choisir = (valeur: EtatDemande | "") => {
    setEtat(valeur);
    setPage(1);
  };
  const accepter = (demande: Demande) => acceptation.mutate({ id: demande.id, version: demande.version,
    transition: { acte: "repondre", reponse: { acceptee: true, motif: "" } } },
  { onSuccess: () => setAnnonce(t("creditsFournisseur.annonce.acceptee", { numero: demande.numero })) });
  const refusee = (numero: string) => {
    setAnnonce(t("creditsFournisseur.annonce.refusee", { numero }));
    setModale(null);
  };
  return (
    <main>
      <h1>{t("creditsFournisseur.titre")}</h1>
      <p>{t("creditsFournisseur.explication")}</p>
      <FiltreEtat etat={etat} onChoisir={choisir} />
      <p role="status" aria-live="polite" className="annonce">{annonce}</p>
      {acceptation.isError && <AlerteErreur erreur={acceptation.error} />}
      <ListeCredits etat={etat} page={page} onPage={setPage} enCours={acceptation.isPending} onAccepter={accepter} onOuvrir={setModale} />
      <ModaleCredits modale={modale} onRefusee={refusee} onFermer={() => setModale(null)} />
    </main>
  );
}
