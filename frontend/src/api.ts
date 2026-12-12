const BASE: string = import.meta.env.VITE_API_URL ?? '/api';

export const session = {
  get: () => { try { return sessionStorage.getItem('token'); } catch { return null; } },
  set: (t: string | null) => {
    try { if (t) sessionStorage.setItem('token', t); else sessionStorage.removeItem('token'); } catch { /* not persisted */ }
  },
};

const unauthorised = () => { session.set(null); window.dispatchEvent(new window.Event('signed-out')); };

export async function api<T>(path: string, method = 'GET', body?: unknown): Promise<T> {
  const headers: Record<string, string> = {};
  const token = session.get();
  if (token) headers.Authorization = `Bearer ${token}`;
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  let res: Response;
  try {
    res = await fetch(BASE + path, { method, headers, body: body === undefined ? undefined : JSON.stringify(body) });
  } catch {
    throw new Error('Cannot reach the server. Check that the backend is running on port 8080.');
  }
  if (res.status === 401 && path !== '/auth/login') unauthorised();
  if (!res.ok) {
    const err = await res.json().catch(() => null);
    const fields = err?.fieldErrors ? ' ' + Object.values(err.fieldErrors).join('. ') : '';
    throw new Error((err?.message ?? `Request failed (${res.status}).`) + fields);
  }
  return (res.status === 204 ? undefined : await res.json()) as T;
}

/** XMLHttpRequest, because fetch cannot report upload progress. */
export function upload<T>(path: string, file: File, jobId: number, onProgress: (pct: number) => void): Promise<T> {
  return new Promise((resolve, reject) => {
    const xhr = new XMLHttpRequest();
    xhr.open('POST', BASE + path);
    const token = session.get();
    if (token) xhr.setRequestHeader('Authorization', `Bearer ${token}`);
    xhr.upload.onprogress = (e) => e.lengthComputable && onProgress(Math.round((e.loaded / e.total) * 100));
    xhr.onerror = () => reject(new Error('Upload failed. Check the connection.'));
    xhr.onload = () => {
      let body: any = null;
      try { body = JSON.parse(xhr.responseText); } catch { /* non-JSON */ }
      if (xhr.status === 401) unauthorised();
      if (xhr.status >= 200 && xhr.status < 300) resolve(body as T);
      else reject(new Error(body?.message ?? `Upload failed (${xhr.status}).`));
    };
    const data = new FormData();
    data.append('file', file);
    data.append('jobProfileId', String(jobId));
    xhr.send(data);
  });
}

export function downloadCsv(name: string, rows: (string | number | null | undefined)[][]) {
  const cell = (v: unknown) => {
    let s = String(v ?? '');
    if (/^[=+\-@\t\r]/.test(s)) s = "'" + s; // stop spreadsheet formula injection
    return `"${s.replace(/"/g, '""')}"`;
  };
  const blob = new Blob(['﻿' + rows.map((r) => r.map(cell).join(',')).join('\r\n')], { type: 'text/csv' });
  const a = document.createElement('a');
  a.href = URL.createObjectURL(blob);
  a.download = name;
  a.click();
  URL.revokeObjectURL(a.href);
}
