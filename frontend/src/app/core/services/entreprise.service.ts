import { HttpClient } from '@angular/common/http';
import { inject, Injectable, signal } from '@angular/core';
import { map, Observable, tap } from 'rxjs';
import { API, chargerToutes, traduireErreur } from '../api';
import { Entreprise } from '../models';
import { CandidatureService } from './candidature.service';

export type EntrepriseSaisie = Omit<Entreprise, 'id'>;

/** L'API peut renvoyer null pour les champs facultatifs : l'interface Angular attend du texte. */
function normaliser(e: Entreprise): Entreprise {
  return {
    ...e,
    secteur: e.secteur ?? '',
    ville: e.ville ?? '',
    siteWeb: e.siteWeb ?? '',
    contactNom: e.contactNom ?? '',
    contactEmail: e.contactEmail ?? '',
    contactTel: e.contactTel ?? '',
  };
}

/** API : /api/entreprises */
@Injectable({ providedIn: 'root' })
export class EntrepriseService {
  private readonly http = inject(HttpClient);
  private readonly candidatureService = inject(CandidatureService);

  readonly entreprises = signal<Entreprise[]>([]);

  /** GET /api/entreprises (toutes les pages). */
  charger(): Observable<void> {
    return chargerToutes<Entreprise>(this.http, 'entreprises').pipe(
      tap((liste) => this.entreprises.set(liste.map(normaliser))),
      map(() => undefined),
      traduireErreur(),
    );
  }

  parId(id: number): Entreprise | undefined {
    return this.entreprises().find((e) => e.id === id);
  }

  nombreCandidatures(id: number): number {
    return this.candidatureService.candidatures().filter((c) => c.entrepriseId === id).length;
  }

  creer(data: EntrepriseSaisie): Observable<Entreprise> {
    return this.http.post<Entreprise>(`${API}/entreprises`, data).pipe(
      map(normaliser),
      tap((e) => this.entreprises.update((liste) => [...liste, e])),
      traduireErreur(),
    );
  }

  modifier(id: number, data: EntrepriseSaisie): Observable<Entreprise> {
    return this.http.put<Entreprise>(`${API}/entreprises/${id}`, data).pipe(
      map(normaliser),
      tap((e) => this.entreprises.update((liste) => liste.map((x) => (x.id === id ? e : x)))),
      traduireErreur(),
    );
  }

  /** Une entreprise liée à des candidatures ne peut pas être supprimée : le backend répond 409. */
  supprimer(id: number): Observable<void> {
    return this.http.delete<void>(`${API}/entreprises/${id}`).pipe(
      tap(() => this.entreprises.update((liste) => liste.filter((e) => e.id !== id))),
      traduireErreur(),
    );
  }
}
