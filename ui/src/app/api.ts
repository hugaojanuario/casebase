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

export interface Page<T> {
  content: T[];
  totalElements?: number;
}

export interface Caller {
  name: string;
  admin: boolean;
}

export interface AccessKey {
  id: string;
  name: string;
  createdAt: string;
  lastUsedAt: string | null;
  revokedAt: string | null;
}

export interface Repository {
  id: string;
  name: string;
  url: string;
  branch: string | null;
  status: 'QUEUED' | 'SYNCING' | 'READY' | 'FAILED';
  error: string | null;
  codeFiles: number;
  documents: number;
  syncedAt: string | null;
}

export interface CaseSummary {
  id: string;
  externalRef: string | null;
  title: string;
  stack: string[];
  status: 'REGISTERED' | 'INDEXED';
}

export interface DocumentSummary {
  id: string;
  repo: string | null;
  path: string;
  title: string;
  updatedAt: string;
}

export interface Github {
  connected: boolean;
  slug: string | null;
  owner: string | null;
  installUrl: string | null;
}

export interface GithubRepository {
  name: string;
  url: string;
  hidden: boolean;
  archived: boolean;
  registered: boolean;
}

export interface Module {
  id: string;
  system: string;
  name: string;
  description: string | null;
  stack: string[];
  paths: string[];
}

export interface Status {
  content: Record<
    'cases' | 'casesWaiting' | 'documents' | 'documentsWaiting' | 'repositories' | 'codeFiles' | 'codeFilesWaiting' | 'tables'
      | 'savedQueries', number>;
  embeddingModel: string | null;
  gitHosts: string[];
  privateGitHost: string | null;
  redactionTerms: number;
}

export interface TriageStatus {
  chatModel: string | null;
  webhookRepos: string[];
}

const KNOWLEDGE = '/api/knowledge';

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

  me(): Observable<Caller> {
    return this.http.get<Caller>(`${KNOWLEDGE}/access-keys/me`);
  }

  status(): Observable<Status> {
    return this.http.get<Status>(`${KNOWLEDGE}/status`);
  }

  triageStatus(): Observable<TriageStatus> {
    return this.http.get<TriageStatus>('/api/triage/status');
  }

  reindex(): Observable<{ events: number }> {
    return this.http.post<{ events: number }>(`${KNOWLEDGE}/admin/reindex`, null);
  }

  keys(): Observable<Page<AccessKey>> {
    return this.http.get<Page<AccessKey>>(`${KNOWLEDGE}/access-keys`, { params: { size: 100 } });
  }

  createKey(name: string): Observable<{ name: string; key: string }> {
    return this.http.post<{ name: string; key: string }>(`${KNOWLEDGE}/access-keys`, { name });
  }

  revokeKey(id: string): Observable<void> {
    return this.http.delete<void>(`${KNOWLEDGE}/access-keys/${id}`);
  }

  repositories(): Observable<Page<Repository>> {
    return this.http.get<Page<Repository>>(`${KNOWLEDGE}/repositories`, { params: { size: 100 } });
  }

  addRepository(url: string, branch: string): Observable<Repository> {
    return this.http.post<Repository>(`${KNOWLEDGE}/repositories`, { url, branch });
  }

  github(): Observable<Github> {
    return this.http.get<Github>(`${KNOWLEDGE}/github`);
  }

  connectGithub(code: string): Observable<Github> {
    return this.http.post<Github>(`${KNOWLEDGE}/github`, { code });
  }

  disconnectGithub(): Observable<void> {
    return this.http.delete<void>(`${KNOWLEDGE}/github`);
  }

  githubRepositories(): Observable<GithubRepository[]> {
    return this.http.get<GithubRepository[]>(`${KNOWLEDGE}/github/repositories`);
  }

  syncRepository(id: string): Observable<Repository> {
    return this.http.post<Repository>(`${KNOWLEDGE}/repositories/${id}/sync`, null);
  }

  removeRepository(id: string): Observable<void> {
    return this.http.delete<void>(`${KNOWLEDGE}/repositories/${id}`);
  }

  importNotes(kind: 'cases' | 'documents', path: string, file: File): Observable<{ id: string; title: string }> {
    const form = new FormData();
    form.append('file', file);
    form.append('path', path);
    const target = kind === 'cases' ? 'cases/import-notes' : 'documents/import';
    return this.http.post<{ id: string; title: string }>(`${KNOWLEDGE}/${target}`, form);
  }

  cases(): Observable<Page<CaseSummary>> {
    return this.http.get<Page<CaseSummary>>(`${KNOWLEDGE}/cases`, { params: { size: 20 } });
  }

  documents(): Observable<Page<DocumentSummary>> {
    return this.http.get<Page<DocumentSummary>>(`${KNOWLEDGE}/documents`, { params: { size: 20 } });
  }

  remove(kind: 'cases' | 'documents', id: string): Observable<void> {
    return this.http.delete<void>(`${KNOWLEDGE}/${kind}/${id}`);
  }

  modules(): Observable<Page<Module>> {
    return this.http.get<Page<Module>>(`${KNOWLEDGE}/modules`, { params: { size: 100 } });
  }

  saveModule(module: Omit<Module, 'id'>): Observable<Module> {
    return this.http.put<Module>(`${KNOWLEDGE}/modules`, module);
  }
}

export function message(error: HttpErrorResponse): string {
  return error.status === 401 ? 'This key is no longer valid. Log in again.' : (error.error?.detail ?? 'The service did not answer.');
}
