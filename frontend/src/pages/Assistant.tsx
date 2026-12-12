import { useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api';

interface Message { mine: boolean; text: string; ids?: number[]; mode?: string }
const EXAMPLES = ['Top 5 candidates', 'Show candidates with a score above 80', 'Find candidates with Spring Boot and MySQL', 'Common missing skills', 'Summarize the recruitment status'];

export default function Assistant() {
  const [messages, setMessages] = useState<Message[]>([]);
  const [text, setText] = useState('');
  const [busy, setBusy] = useState(false);
  const send = async (question: string) => {
    if (!question.trim() || busy) return;
    setMessages((m) => [...m, { mine: true, text: question }]); setText(''); setBusy(true);
    try {
      const r = await api<{ text: string; candidateIds: number[]; mode: string }>('/assistant', 'POST', { text: question });
      setMessages((m) => [...m, { mine: false, text: r.text, ids: r.candidateIds, mode: r.mode }]);
    } catch (e) { setMessages((m) => [...m, { mine: false, text: (e as Error).message }]); }
    setBusy(false);
  };
  return (
    <div className="chat">
      <div className="hero"><div><h1>AI Assistant</h1><p className="muted">Answers come from stored candidate data. It never changes a candidate’s status.</p></div></div>
      <div className="chips">{EXAMPLES.map((x) => <button key={x} className="chip" onClick={() => send(x)}>{x}</button>)}</div>
      <div className="messages" aria-live="polite">
        {messages.map((m, i) => (
          <div key={i} className={`msg ${m.mine ? 'mine' : ''}`}>
            {m.text}
            {!!m.ids?.length && <div className="chips">{m.ids.map((id) => <Link className="chip" key={id} to={`/candidates?open=${id}`}>Evidence #{id}</Link>)}</div>}
            {m.mode && <small>{m.mode === 'AI' ? 'AI-written from your data; verify against the evidence' : 'Built-in rule-based answer'}</small>}
          </div>
        ))}
        {busy && <div className="msg">Thinking…</div>}
      </div>
      <form className="row" onSubmit={(e) => { e.preventDefault(); void send(text); }}>
        <input className="grow" value={text} maxLength={500} onChange={(e) => setText(e.target.value)} placeholder="Ask about candidates or jobs" aria-label="Question" />
        <button className="primary" disabled={busy || !text.trim()}>Send</button>
      </form>
    </div>
  );
}
