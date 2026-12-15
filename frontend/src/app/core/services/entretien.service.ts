import { HttpClient } from '@angular/common/http';
import { computed, inject, Injectable, signal } from '@angular/core';
import { map, Observable, switchMap, tap } from 'rxjs';
import { API, traduireErreur } from '../api';
import { Entretien } from '../models';
import { CandidatureService } from './candidature.service';

export type EntretienSaisie = Omit<Entretien, 'id'>;

function normaliser(e: Entretien): Entretien {
  return { ...e, lieuOuLien: e.lieuOuLien ?? '', notes: e.notes ?? '' };
}

/** API : GET/POST /api/entretiens, GET/PUT/DELETE /api/entretiens/{id} */
@Injectable({ providedIn: 'root' })
export class EntretienService {
  private readonly http = inject(HttpClient);
  private readonly candidatureService = inject(CandidatureService);

  private readonly brut = signal<Entretien[]>([]);

  /**
   * Entretiens des candidatures qui existent encore : si une candidature est supprimée
   * (le serveur supprime ses entretiens), ils disparaissent aussitôt du calendrier.
   */
  readonly entretiens = computed(() => {
    const ids = new Set(this.candidatureService.candidatures().map((c) => c.id));
    return this.brut().filter((e) => ids.has(e.candidatureId));
  });

  /** GET /api/entretiens (sans période : tous les entretiens de l'utilisateur). */
  charger(): Observable<void> {
    return this.http.get<Entretien[]>(`${API}/entretiens`).pipe(
      tap((liste) => this.brut.set(liste.map(normaliser))),
      map(() => undefined),
      traduireErreur(),
    );
  }

  deCandidature(candidatureId: number): Entretien[] {
    return this.entretiens()
      .filter((e) => e.candidatureId === candidatureId)
      .sort((a, b) => b.dateHeure.localeCompare(a.dateHeure));
  }

  /** Le serveur fait passer une candidature « envoyé » à « entretien » : on recharge ses données. */
  creer(data: EntretienSaisie): Observable<Entretien> {
    return this.http.post<Entretien>(`${API}/entretiens`, data).pipe(
      map(normaliser),
      tap((e) => this.brut.update((liste) => [...liste, e])),
      switchMap((e) => this.candidatureService.rafraichir(e.candidatureId).pipe(map(() => e))),
      traduireErreur(),
    );
  }

  modifier(id: number, data: EntretienSaisie): Observable<Entretien> {
    return this.http.put<Entretien>(`${API}/entretiens/${id}`, data).pipe(
      map(normaliser),
      tap((e) => this.brut.update((liste) => liste.map((x) => (x.id === id ? e : x)))),
      traduireErreur(),
    );
  }

  supprimer(id: number): Observable<void> {
    return this.http.delete<void>(`${API}/entretiens/${id}`).pipe(
      tap(() => this.brut.update((liste) => liste.filter((e) => e.id !== id))),
      traduireErreur(),
    );
  }
}
