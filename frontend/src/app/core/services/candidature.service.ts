import { HttpClient } from '@angular/common/http';
import { inject, Injectable, signal } from '@angular/core';
import { catchError, forkJoin, map, Observable, of, tap } from 'rxjs';
import { API, chargerToutes, traduireErreur } from '../api';
import { Candidature, HistoriqueStatut, Statut } from '../models';

export type CandidatureSaisie = Omit<Candidature, 'id' | 'statut'>;

/** Une ligne d'historique telle que l'API la renvoie dans la fiche (sans id ni candidature). */
interface ChangementApi {
  ancienStatut: Statut | null;
  nouveauStatut: Statut;
  /** Date et heure ISO, ex. « 2026-12-15T11:00:00 ». */
  date: string;
}

/** Fiche renvoyée par GET/POST/PUT/PATCH /api/candidatures/{id} : la candidature + son historique. */
type CandidatureDetailApi = Candidature & { historique: ChangementApi[] };

/** L'API peut renvoyer null pour la source et les notes : l'interface Angular attend du texte. */
function normaliser(c: Candidature): Candidature {
  return { ...c, source: c.source ?? '', notes: c.notes ?? '' };
}

/** Sépare la candidature de son historique (le reste de l'application garde ses deux listes). */
function decouper(d: CandidatureDetailApi): { candidature: Candidature; historique: HistoriqueStatut[] } {
  const { historique, ...champs } = d;
  const n = historique.length;
  return {
    candidature: normaliser(champs as Candidature),
    // L'API renvoie le plus récent d'abord : on numérote pour que le plus récent ait le plus grand id.
    historique: historique.map((h, i) => ({ ...h, id: n - i, candidatureId: d.id })),
  };
}

/** API : /api/candidatures, PATCH /{id}/statut. L'historique vient avec la fiche (GET /{id}). */
@Injectable({ providedIn: 'root' })
export class CandidatureService {
  private readonly http = inject(HttpClient);

  readonly candidatures = signal<Candidature[]>([]);
  readonly historique = signal<HistoriqueStatut[]>([]);
  /** Vrai une fois la liste reçue (évite d'afficher « introuvable » pendant le chargement). */
  readonly chargee = signal(false);

  /** GET /api/candidatures (toutes les pages). */
  charger(): Observable<void> {
    return chargerToutes<Candidature>(this.http, 'candidatures').pipe(
      tap((liste) => {
        this.candidatures.set(liste.map(normaliser));
        this.chargee.set(true);
      }),
      map(() => undefined),
      traduireErreur(),
    );
  }

  /** GET /api/candidatures/{id} : met à jour la candidature ET son historique. */
  chargerDetail(id: number): Observable<void> {
    return this.http.get<CandidatureDetailApi>(`${API}/candidatures/${id}`).pipe(
      tap((d) => this.appliquer(d)),
      map(() => undefined),
      traduireErreur(),
    );
  }

  /**
   * Recharge les candidatures (et la fiche de l'une d'elles) après un changement fait par le
   * serveur lui-même, par exemple un entretien ajouté qui fait passer « envoyé » à « entretien ».
   * Les erreurs sont ignorées : l'action principale a déjà réussi.
   */
  rafraichir(candidatureId?: number): Observable<void> {
    const sansErreur = (o: Observable<void>) => o.pipe(catchError(() => of(undefined)));
    const taches = [sansErreur(this.charger())];
    if (candidatureId !== undefined) taches.push(sansErreur(this.chargerDetail(candidatureId)));
    return forkJoin(taches).pipe(map(() => undefined));
  }

  parId(id: number): Candidature | undefined {
    return this.candidatures().find((c) => c.id === id);
  }

  historiqueDe(candidatureId: number): HistoriqueStatut[] {
    return this.historique()
      .filter((h) => h.candidatureId === candidatureId)
      .sort((a, b) => b.date.localeCompare(a.date) || b.id - a.id);
  }

  /** Une nouvelle candidature a le statut « envoyé » (fixé par le serveur, qui écrit aussi l'historique). */
  /**
   * envoyerParEmail : true/false force l'envoi à l'entreprise pour cette candidature ;
   * absent = préférence « envoi automatique » de l'utilisateur. Le résultat revient dans statutEmail.
   */
  creer(data: CandidatureSaisie, envoyerParEmail?: boolean): Observable<Candidature> {
    return this.http.post<CandidatureDetailApi>(`${API}/candidatures`, { ...data, envoyerParEmail }).pipe(
      map((d) => this.appliquer(d)),
      traduireErreur(),
    );
  }

  modifier(id: number, data: CandidatureSaisie): Observable<Candidature> {
    return this.http.put<CandidatureDetailApi>(`${API}/candidatures/${id}`, data).pipe(
      map((d) => this.appliquer(d)),
      traduireErreur(),
    );
  }

  /**
   * POST /api/candidatures/{id}/relance : relance par e-mail au contact de l'entreprise.
   * Le serveur note la relance (derniereRelance, nbRelances) : le délai de 10 jours repart.
   */
  relancer(id: number): Observable<Candidature> {
    return this.http.post<CandidatureDetailApi>(`${API}/candidatures/${id}/relance`, null).pipe(
      map((d) => this.appliquer(d)),
      traduireErreur(),
    );
  }

  /** Supprime aussi ses entretiens et son historique (côté serveur). */
  supprimer(id: number): Observable<void> {
    return this.http.delete<void>(`${API}/candidatures/${id}`).pipe(
      tap(() => {
        this.candidatures.update((liste) => liste.filter((c) => c.id !== id));
        this.historique.update((liste) => liste.filter((h) => h.candidatureId !== id));
      }),
      traduireErreur(),
    );
  }

  /** Les transitions interdites sont refusées par le serveur (409) avec un message en français. */
  changerStatut(id: number, nouveau: Statut): Observable<Candidature> {
    return this.http.patch<CandidatureDetailApi>(`${API}/candidatures/${id}/statut`, { statut: nouveau }).pipe(
      map((d) => this.appliquer(d)),
      traduireErreur(),
    );
  }

  /** Range la fiche reçue : candidature mise à jour (ou ajoutée en tête) + historique remplacé. */
  private appliquer(d: CandidatureDetailApi): Candidature {
    const { candidature, historique } = decouper(d);
    this.candidatures.update((liste) =>
      liste.some((c) => c.id === candidature.id)
        ? liste.map((c) => (c.id === candidature.id ? candidature : c))
        : [candidature, ...liste],
    );
    this.historique.update((liste) => [...liste.filter((h) => h.candidatureId !== candidature.id), ...historique]);
    return candidature;
  }
}
