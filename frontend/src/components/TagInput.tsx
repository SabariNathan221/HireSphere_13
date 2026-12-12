import { useState } from 'react';
import type { KeyboardEvent } from 'react';
import { X } from 'lucide-react';

interface Props {
  id: string;
  value: string[];
  onChange: (next: string[]) => void;
  placeholder?: string;
}

/** Type a skill and press Enter or comma to add it; Backspace on an empty field removes the last one. */
export function TagInput({ id, value, onChange, placeholder }: Props) {
  const [draft, setDraft] = useState('');

  const add = (raw: string) => {
    const skill = raw.trim().replace(/\s+/g, ' ');
    if (skill && !value.some((v) => v.toLowerCase() === skill.toLowerCase())) {
      onChange([...value, skill]);
    }
    setDraft('');
  };

  const onKeyDown = (e: KeyboardEvent<HTMLInputElement>) => {
    if (e.key === 'Enter' || e.key === ',') {
      e.preventDefault();
      add(draft);
    } else if (e.key === 'Backspace' && draft === '' && value.length > 0) {
      onChange(value.slice(0, -1));
    }
  };

  return (
    <div className="tags">
      {value.map((skill) => (
        <span className="tag" key={skill}>
          {skill}
          <button type="button" aria-label={`Remove ${skill}`} onClick={() => onChange(value.filter((v) => v !== skill))}>
            <X size={12} />
          </button>
        </span>
      ))}
      <input
        id={id}
        value={draft}
        onChange={(e) => setDraft(e.target.value)}
        onKeyDown={onKeyDown}
        onBlur={() => draft.trim() && add(draft)}
        placeholder={value.length === 0 ? placeholder : ''}
        maxLength={80}
      />
    </div>
  );
}
