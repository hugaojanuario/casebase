import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

export interface CaseHit {
  id: string;
  externalRef: string | null;
  title: string;
  stack: string[];
  summary: string;
  score: number;
}

export interface SolvedCase {
  id: string;
  title: string;
  symptom: string;
  rootCause: string | null;
  solution: string;
  filesChanged: string[];
}

export interface TriageResult {
  stack: string | null;
  probableCause: string | null;
  confidence: number | null;
  suspectFiles: { path: string; reason: string }[];
  similarCases: { id: string; externalRef: string | null; title: string }[];
  degraded: boolean;
  cached: boolean;
  model: string | null;
  latencyMs: number;
}

export interface EvalRun {
  id: string;
  datasetVersion: string;
  config: Record<string, string>;
  metrics: Record<string, number>;
  createdAt: string;
}

@Injectable({ providedIn: 'root' })
export class Api {
  private readonly http = inject(HttpClient);

  search(q: string, stack: string): Observable<CaseHit[]> {
    return this.http.get<CaseHit[]>('/api/knowledge/cases/search', { params: stack ? { q, stack } : { q } });
  }

  solvedCase(id: string): Observable<SolvedCase> {
    return this.http.get<SolvedCase>(`/api/knowledge/cases/${id}`);
  }

  triage(description: string): Observable<TriageResult> {
    return this.http.post<TriageResult>('/api/triage/triages', { description });
  }

  evalRuns(): Observable<{ content: EvalRun[] }> {
    return this.http.get<{ content: EvalRun[] }>('/api/triage/eval-runs', { params: { size: 50 } });
  }
}

export function message(error: HttpErrorResponse): string {
  return error.status === 401 ? 'Type a valid API key above.' : (error.error?.detail ?? 'The service did not answer.');
}
