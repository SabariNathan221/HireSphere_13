import { useState } from 'react';
import { Link } from 'react-router-dom';
import { UploadCloud } from 'lucide-react';
import { upload } from '../api';
import { Badge, JobSelect, Score, useUi } from '../components/ui';
import type { Candidate } from '../types';

interface Item { key: string; file: File; pct: number; state: 'queued' | 'uploading' | 'screening' | 'done' | 'failed'; result?: Candidate; error?: string }

export default function Studio() {
  const { toast } = useUi();
  const [job, setJob] = useState<number | ''>('');
  const [items, setItems] = useState<Item[]>([]);
  const [busy, setBusy] = useState(false);
  const [over, setOver] = useState(false);
  const patch = (key: string, p: Partial<Item>) => setItems((all) => all.map((i) => (i.key === key ? { ...i, ...p } : i)));

  const add = (files: FileList | null) => {
    const next: Item[] = [];
    for (const file of Array.from(files ?? [])) {
      const error = !/\.(pdf|docx)$/i.test(file.name) ? 'Only PDF and DOCX files are supported.' : file.size > 5 * 1024 * 1024 ? 'File is larger than 5 MB.' : file.size === 0 ? 'File is empty.' : undefined;
      next.push({ key: `${file.name}-${file.size}-${Math.random()}`, file, pct: 0, state: error ? 'failed' : 'queued', error });
    }
    setItems((all) => [...all, ...next]);
  };

  const run = async () => {
    if (!job) return;
    setBusy(true);
    let done = 0;
    for (const item of items.filter((i) => i.state === 'queued')) {
      patch(item.key, { state: 'uploading' });
      try {
        const result = await upload<Candidate>('/screenings', item.file, job, (pct) => patch(item.key, { pct, state: pct === 100 ? 'screening' : 'uploading' }));
        patch(item.key, { state: 'done', result, pct: 100 }); done++;
      } catch (e) { patch(item.key, { state: 'failed', error: (e as Error).message }); }
    }
    setBusy(false);
    toast(`${done} resume(s) screened`);
  };

  const csv = async (file: File) => {
    if (!job) return toast('Choose a job opening first', true);
    setBusy(true);
    try {
      const r = await upload<{ imported: number; skipped: number; errors: string[] }>('/screenings/import-csv', file, job, () => {});
      toast(`${r.imported} imported, ${r.skipped} skipped. ${r.errors.slice(0, 2).join(' ')}`, r.skipped > 0);
    } catch (e) { toast((e as Error).message, true); }
    setBusy(false);
  };

  const queued = items.filter((i) => i.state === 'queued').length;
  const finished = items.filter((i) => i.state === 'done' || i.state === 'failed').length;
  return (
    <>
      <div className="hero"><div><h1>Screening Studio</h1><p className="muted">Upload resumes and score them against one job opening.</p></div><JobSelect value={job} onChange={setJob} all={false} /></div>
      <label className={`drop ${over ? 'over' : ''}`} onDragOver={(e) => { e.preventDefault(); setOver(true); }} onDragLeave={() => setOver(false)}
        onDrop={(e) => { e.preventDefault(); setOver(false); add(e.dataTransfer.files); }}>
        <UploadCloud size={34} /><strong>Drop PDF or DOCX resumes here</strong><span className="muted">or click to browse · 5 MB each · scanned images are not supported</span>
        <input type="file" multiple accept=".pdf,.docx" onChange={(e) => { add(e.target.files); e.target.value = ''; }} />
      </label>
      <div className="row">
        <button className="primary" disabled={!job || !queued || busy} onClick={run}>{busy ? 'Working…' : `Screen ${queued} resume(s)`}</button>
        <button disabled={!items.length || busy} onClick={() => setItems([])}>Clear list</button>
        <label className="button">Import CSV<input type="file" accept=".csv" hidden disabled={busy} onChange={(e) => { const f = e.target.files?.[0]; if (f) void csv(f); e.target.value = ''; }} /></label>
        {!job && <span className="muted">Choose a job opening to start.</span>}
      </div>
      {items.length > 0 && (
        <section className="card">
          <div className="row between"><h3>Screening progress</h3><span>{finished}/{items.length}</span></div>
          <progress max={items.length} value={finished} />
          <ul className="people">{items.map((i) => (
            <li key={i.key}>
              {i.result ? <Score value={i.result.overallScore} /> : <span className={`score ${i.state === 'failed' ? 'low' : ''}`}>{i.state === 'failed' ? '!' : '·'}</span>}
              <div className="grow">{i.result ? <Link to={`/candidates?open=${i.result.id}`}>{i.result.candidateName}</Link> : i.file.name}
                <small>{i.error ?? (i.state === 'uploading' ? `Uploading ${i.pct}%` : i.state === 'screening' ? 'Extracting and scoring…' : i.state)}{i.result?.warnings.length ? ` · ${i.result.warnings.join(' ')}` : ''}</small>
                {i.state === 'uploading' && <progress max={100} value={i.pct} />}{i.state === 'screening' && <progress />}
              </div>
              {i.result && <Badge value={i.result.eligibility} />}
            </li>
          ))}</ul>
        </section>
      )}
    </>
  );
}
