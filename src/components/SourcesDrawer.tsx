import { useEffect, useState, type FormEvent } from 'react';
import {
  ArrowUpRight,
  BadgeCheck,
  CheckCircle2,
  ExternalLink,
  Link2,
  Plus,
  Trash2,
  X,
} from 'lucide-react';
import type { CivicPromise, PromiseStatus, SourceVerification } from '../types';
import { formatShortDate, ROLE_LABELS, STATUS_META, validateSourceUrl } from '../utils';

interface SourcesDrawerProps {
  promise: CivicPromise | null;
  verifications: SourceVerification[];
  initialShowForm: boolean;
  currentUserId: string | null;
  onClose: () => void;
  onSubmitVerification: (payload: {
    promiseId: string;
    verdict: PromiseStatus;
    sourceUrl: string;
    sourceTitle: string;
    sourceDomain: string;
    note: string;
  }) => Promise<boolean>;
  onDeleteVerification: (verificationId: string) => Promise<void>;
}

const VERDICT_CHOICES: PromiseStatus[] = ['kept', 'in_progress', 'broken', 'pending'];

export function SourcesDrawer({
  promise,
  verifications,
  initialShowForm,
  currentUserId,
  onClose,
  onSubmitVerification,
  onDeleteVerification,
}: SourcesDrawerProps) {
  const [showForm, setShowForm] = useState(initialShowForm);
  const [verdict, setVerdict] = useState<PromiseStatus>('kept');
  const [sourceUrl, setSourceUrl] = useState('');
  const [sourceTitle, setSourceTitle] = useState('');
  const [note, setNote] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [deletingId, setDeletingId] = useState<string | null>(null);

  useEffect(() => {
    if (promise) {
      setShowForm(initialShowForm);
      setVerdict(promise.status === 'kept' ? 'kept' : 'kept');
      setSourceUrl('');
      setSourceTitle('');
      setNote('');
      setError(null);
    }
  }, [promise, initialShowForm]);

  if (!promise) {
    return null;
  }

  const urlCheck = sourceUrl.trim() ? validateSourceUrl(sourceUrl) : null;

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    if (!promise) return;

    const validated = validateSourceUrl(sourceUrl);
    if (!validated.valid) {
      setError(validated.error);
      return;
    }

    const cleanTitle = sourceTitle.trim();
    if (cleanTitle.length < 3 || cleanTitle.length > 140) {
      setError('Enter a brief source title (3–140 characters).');
      return;
    }

    const cleanNote = note.trim();
    if (cleanNote.length < 10 || cleanNote.length > 500) {
      setError('Explain in 10–500 characters how this source confirms the status.');
      return;
    }

    setError(null);
    setSubmitting(true);
    try {
      const ok = await onSubmitVerification({
        promiseId: promise.id,
        verdict,
        sourceUrl: validated.url,
        sourceTitle: cleanTitle,
        sourceDomain: validated.domain,
        note: cleanNote,
      });
      if (ok) {
        setSourceUrl('');
        setSourceTitle('');
        setNote('');
        setShowForm(false);
      }
    } finally {
      setSubmitting(false);
    }
  }

  async function handleDelete(id: string) {
    setDeletingId(id);
    try {
      await onDeleteVerification(id);
    } finally {
      setDeletingId(null);
    }
  }

  return (
    <div
      className="sheet-backdrop"
      role="dialog"
      aria-modal="true"
      aria-labelledby="sources-drawer-title"
      onClick={(e) => {
        if (e.target === e.currentTarget) onClose();
      }}
    >
      <div className="sheet-panel">
        <header className="sheet-header">
          <div>
            <p className="sheet-eyebrow">
              {ROLE_LABELS[promise.officialRole]} · {promise.officialName}
            </p>
            <h3 id="sources-drawer-title" className="sheet-title">
              Source Verification Log
            </h3>
          </div>
          <button
            type="button"
            id="close-sources-drawer-btn"
            className="icon-close-btn"
            onClick={onClose}
            aria-label="Close source verification log"
          >
            <X size={20} aria-hidden="true" />
          </button>
        </header>

        <div className="sheet-body">
          <div className="drawer-promise-summary">
            <p className="drawer-promise-quote">“{promise.title}”</p>
            <div className="drawer-summary-actions">
              <button
                type="button"
                id="toggle-verify-form-btn"
                className={`primary-btn ${showForm ? 'is-muted' : ''}`}
                onClick={() => setShowForm((prev) => !prev)}
              >
                {showForm ? (
                  <>
                    <X size={16} aria-hidden="true" />
                    <span>Hide form</span>
                  </>
                ) : (
                  <>
                    <Plus size={16} aria-hidden="true" />
                    <span>Submit source confirmation</span>
                  </>
                )}
              </button>
            </div>
          </div>

          {showForm && (
            <form className="verify-form" onSubmit={handleSubmit} noValidate>
              <div className="form-header-note">
                <BadgeCheck size={16} aria-hidden="true" />
                <span>
                  A public source link is required to confirm whether this goal was completed,
                  remains in progress, or was broken.
                </span>
              </div>

              <div className="field-group">
                <label className="field-label">Goal status verdict</label>
                <div className="verdict-grid" role="radiogroup" aria-label="Goal status verdict">
                  {VERDICT_CHOICES.map((choice) => (
                    <button
                      key={choice}
                      type="button"
                      role="radio"
                      aria-checked={verdict === choice}
                      className={`verdict-option verdict-${choice} ${
                        verdict === choice ? 'is-selected' : ''
                      }`}
                      onClick={() => setVerdict(choice)}
                    >
                      <span className="verdict-title">{STATUS_META[choice].label}</span>
                      <span className="verdict-desc">{STATUS_META[choice].description}</span>
                    </button>
                  ))}
                </div>
              </div>

              <div className="field-group">
                <label htmlFor="verify-source-url" className="field-label">
                  Confirming source URL <span className="req-star">*</span>
                </label>
                <div className="url-input-wrap">
                  <Link2 size={15} className="url-input-icon" aria-hidden="true" />
                  <input
                    id="verify-source-url"
                    type="url"
                    className="text-input has-icon"
                    placeholder="https://city.gov/report-or-news-article"
                    value={sourceUrl}
                    onChange={(e) => setSourceUrl(e.target.value)}
                    maxLength={500}
                    required
                  />
                </div>
                {urlCheck && urlCheck.valid && (
                  <p className="field-hint field-hint-ok">
                    <CheckCircle2 size={13} aria-hidden="true" />
                    Source domain verified: <strong>{urlCheck.domain}</strong>
                  </p>
                )}
                {urlCheck && !urlCheck.valid && (
                  <p className="field-hint field-hint-err">{urlCheck.error}</p>
                )}
              </div>

              <div className="field-group">
                <label htmlFor="verify-source-title" className="field-label">
                  Source title or outlet <span className="req-star">*</span>
                </label>
                <input
                  id="verify-source-title"
                  type="text"
                  className="text-input"
                  placeholder="e.g., City Comptroller 2026 Audit or AP News"
                  value={sourceTitle}
                  onChange={(e) => setSourceTitle(e.target.value)}
                  maxLength={140}
                  required
                />
              </div>

              <div className="field-group">
                <label htmlFor="verify-note" className="field-label">
                  Evidence summary <span className="req-star">*</span>
                </label>
                <textarea
                  id="verify-note"
                  className="text-area"
                  rows={3}
                  placeholder="Summarize the key fact or milestone from this source confirming whether the goal was completed."
                  value={note}
                  onChange={(e) => setNote(e.target.value)}
                  maxLength={500}
                  required
                />
                <span className="char-count">{note.length} / 500</span>
              </div>

              {error && (
                <div className="form-alert" role="alert">
                  {error}
                </div>
              )}

              <button
                type="submit"
                id="submit-verification-btn"
                className="submit-btn"
                disabled={submitting}
              >
                {submitting
                  ? 'Publishing verification…'
                  : currentUserId
                    ? 'Publish source confirmation'
                    : 'Sign in with Google & publish'}
              </button>
            </form>
          )}

          <section className="timeline-section" aria-label="Submitted source confirmations">
            <h4 className="timeline-heading">
              Community Confirmations ({verifications.length})
            </h4>

            {verifications.length === 0 ? (
              <p className="timeline-empty">
                No follow-up verifications yet. Add a primary source above to confirm whether this
                goal was completed.
              </p>
            ) : (
              <ul className="timeline-list">
                {verifications.map((ver) => (
                  <li key={ver.id} className="timeline-item">
                    <div className="timeline-item-top">
                      <span className={`status-stamp status-stamp-${ver.verdict} is-compact`}>
                        {STATUS_META[ver.verdict].shortLabel}
                      </span>
                      <span className="timeline-meta">
                        {ver.authorName} · {formatShortDate(ver.createdAt)}
                      </span>
                      {currentUserId && currentUserId === ver.ownerId && (
                        <button
                          type="button"
                          className="mini-delete-btn"
                          disabled={deletingId === ver.id}
                          onClick={() => handleDelete(ver.id)}
                          aria-label="Delete your verification"
                          title="Delete your verification"
                        >
                          <Trash2 size={13} aria-hidden="true" />
                        </button>
                      )}
                    </div>
                    <p className="timeline-note">{ver.note}</p>
                    <a
                      className="timeline-source-link"
                      href={ver.sourceUrl}
                      target="_blank"
                      rel="noopener noreferrer"
                    >
                      <ExternalLink size={13} aria-hidden="true" />
                      <span className="timeline-source-domain">{ver.sourceDomain}</span>
                      <span className="timeline-source-title">{ver.sourceTitle}</span>
                      <ArrowUpRight size={13} aria-hidden="true" />
                    </a>
                  </li>
                ))}
              </ul>
            )}

            <h4 className="timeline-heading">Original Promise Source</h4>
            <div className="timeline-item is-original">
              <div className="timeline-item-top">
                <span className={`status-stamp status-stamp-${promise.status} is-compact`}>
                  INITIAL · {STATUS_META[promise.status].shortLabel}
                </span>
                <span className="timeline-meta">
                  {promise.authorName} · {formatShortDate(promise.createdAt)}
                </span>
              </div>
              <a
                className="timeline-source-link"
                href={promise.sourceUrl}
                target="_blank"
                rel="noopener noreferrer"
              >
                <ExternalLink size={13} aria-hidden="true" />
                <span className="timeline-source-domain">{promise.sourceDomain}</span>
                <span className="timeline-source-title">{promise.sourceTitle}</span>
                <ArrowUpRight size={13} aria-hidden="true" />
              </a>
            </div>
          </section>
        </div>
      </div>
    </div>
  );
}
