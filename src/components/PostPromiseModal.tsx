import { useState, type FormEvent } from 'react';
import { CheckCircle2, Link2, ShieldCheck, X } from 'lucide-react';
import type { BackdropKey, OfficialRole, PolicyCategory, PromiseStatus } from '../types';
import {
  BACKDROP_OPTIONS,
  CATEGORY_LABELS,
  ROLE_LABELS,
  STATUS_META,
  validateSourceUrl,
} from '../utils';

interface PostPromiseModalProps {
  open: boolean;
  isSignedIn: boolean;
  onClose: () => void;
  onCreatePromise: (payload: {
    officialName: string;
    officialRole: OfficialRole;
    location: string;
    category: PolicyCategory;
    title: string;
    details: string;
    targetDate: string;
    status: PromiseStatus;
    sourceUrl: string;
    sourceTitle: string;
    sourceDomain: string;
    backdropKey: BackdropKey;
  }) => Promise<boolean>;
}

const ROLES = Object.keys(ROLE_LABELS) as OfficialRole[];
const CATEGORIES = Object.keys(CATEGORY_LABELS) as PolicyCategory[];
const STATUSES: PromiseStatus[] = ['pending', 'in_progress', 'kept', 'broken'];

export function PostPromiseModal({
  open,
  isSignedIn,
  onClose,
  onCreatePromise,
}: PostPromiseModalProps) {
  const [officialName, setOfficialName] = useState('');
  const [officialRole, setOfficialRole] = useState<OfficialRole>('mayor');
  const [location, setLocation] = useState('');
  const [category, setCategory] = useState<PolicyCategory>('transit');
  const [title, setTitle] = useState('');
  const [details, setDetails] = useState('');
  const [targetDate, setTargetDate] = useState('2027-12-31');
  const [status, setStatus] = useState<PromiseStatus>('pending');
  const [sourceUrl, setSourceUrl] = useState('');
  const [sourceTitle, setSourceTitle] = useState('');
  const [backdropKey, setBackdropKey] = useState<BackdropKey>('city-hall');
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  if (!open) {
    return null;
  }

  const urlCheck = sourceUrl.trim() ? validateSourceUrl(sourceUrl) : null;

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();

    const cleanOfficial = officialName.trim();
    const cleanLocation = location.trim();
    const cleanTitle = title.trim();
    const cleanDetails = details.trim();
    const cleanTarget = targetDate.trim();
    const cleanSourceTitle = sourceTitle.trim();

    if (cleanOfficial.length < 2 || cleanOfficial.length > 100) {
      setError('Enter the official, city, or governing body name (2–100 characters).');
      return;
    }
    if (cleanLocation.length < 2 || cleanLocation.length > 80) {
      setError('Enter a city, state, or country (2–80 characters).');
      return;
    }
    if (cleanTitle.length < 10 || cleanTitle.length > 160) {
      setError('Write a clear promise headline (10–160 characters).');
      return;
    }
    if (cleanDetails.length < 15 || cleanDetails.length > 600) {
      setError('Add measurable details about the promised goal (15–600 characters).');
      return;
    }
    if (cleanTarget.length < 4 || cleanTarget.length > 32) {
      setError('Specify a target date or timeframe (e.g., 2027-12-31 or Q4 2027).');
      return;
    }

    const validatedUrl = validateSourceUrl(sourceUrl);
    if (!validatedUrl.valid) {
      setError(validatedUrl.error);
      return;
    }
    if (cleanSourceTitle.length < 3 || cleanSourceTitle.length > 140) {
      setError('Add a source title or publication label (3–140 characters).');
      return;
    }

    setError(null);
    setSubmitting(true);
    try {
      const ok = await onCreatePromise({
        officialName: cleanOfficial,
        officialRole,
        location: cleanLocation,
        category,
        title: cleanTitle,
        details: cleanDetails,
        targetDate: cleanTarget,
        status,
        sourceUrl: validatedUrl.url,
        sourceTitle: cleanSourceTitle,
        sourceDomain: validatedUrl.domain,
        backdropKey,
      });
      if (ok) {
        setOfficialName('');
        setLocation('');
        setTitle('');
        setDetails('');
        setSourceUrl('');
        setSourceTitle('');
        setStatus('pending');
        onClose();
      }
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div
      className="sheet-backdrop"
      role="dialog"
      aria-modal="true"
      aria-labelledby="post-promise-title"
      onClick={(e) => {
        if (e.target === e.currentTarget) onClose();
      }}
    >
      <div className="sheet-panel sheet-panel-tall">
        <header className="sheet-header">
          <div>
            <p className="sheet-eyebrow">New Civic Record</p>
            <h3 id="post-promise-title" className="sheet-title">
              Log a Public Promise
            </h3>
          </div>
          <button
            type="button"
            id="close-post-modal-btn"
            className="icon-close-btn"
            onClick={onClose}
            aria-label="Close post promise form"
          >
            <X size={20} aria-hidden="true" />
          </button>
        </header>

        <div className="sheet-body">
          <form className="post-form" onSubmit={handleSubmit} noValidate>
            <div className="form-header-note">
              <ShieldCheck size={16} aria-hidden="true" />
              <span>
                Every promise on Kept requires a verifiable primary source URL (official press
                release, budget document, or news report).
              </span>
            </div>

            <div className="field-row">
              <div className="field-group">
                <label htmlFor="post-official" className="field-label">
                  Official or City <span className="req-star">*</span>
                </label>
                <input
                  id="post-official"
                  type="text"
                  className="text-input"
                  placeholder="e.g., Mayor Karen Bass or City of Denver"
                  value={officialName}
                  onChange={(e) => setOfficialName(e.target.value)}
                  maxLength={100}
                  required
                />
              </div>
              <div className="field-group">
                <label htmlFor="post-location" className="field-label">
                  Location <span className="req-star">*</span>
                </label>
                <input
                  id="post-location"
                  type="text"
                  className="text-input"
                  placeholder="e.g., Denver, CO"
                  value={location}
                  onChange={(e) => setLocation(e.target.value)}
                  maxLength={80}
                  required
                />
              </div>
            </div>

            <div className="field-row">
              <div className="field-group">
                <label htmlFor="post-role" className="field-label">
                  Office level
                </label>
                <select
                  id="post-role"
                  className="select-input"
                  value={officialRole}
                  onChange={(e) => setOfficialRole(e.target.value as OfficialRole)}
                >
                  {ROLES.map((role) => (
                    <option key={role} value={role}>
                      {ROLE_LABELS[role]}
                    </option>
                  ))}
                </select>
              </div>
              <div className="field-group">
                <label htmlFor="post-category" className="field-label">
                  Policy area
                </label>
                <select
                  id="post-category"
                  className="select-input"
                  value={category}
                  onChange={(e) => setCategory(e.target.value as PolicyCategory)}
                >
                  {CATEGORIES.map((cat) => (
                    <option key={cat} value={cat}>
                      {CATEGORY_LABELS[cat]}
                    </option>
                  ))}
                </select>
              </div>
            </div>

            <div className="field-group">
              <label htmlFor="post-title" className="field-label">
                Promised goal headline <span className="req-star">*</span>
              </label>
              <input
                id="post-title"
                type="text"
                className="text-input"
                placeholder="e.g., Build 40 miles of protected downtown bike lanes by 2027"
                value={title}
                onChange={(e) => setTitle(e.target.value)}
                maxLength={160}
                required
              />
              <span className="char-count">{title.length} / 160</span>
            </div>

            <div className="field-group">
              <label htmlFor="post-details" className="field-label">
                Measurable commitment details <span className="req-star">*</span>
              </label>
              <textarea
                id="post-details"
                className="text-area"
                rows={3}
                placeholder="What specific benchmark, budget, or deliverable confirms whether this goal was met?"
                value={details}
                onChange={(e) => setDetails(e.target.value)}
                maxLength={600}
                required
              />
              <span className="char-count">{details.length} / 600</span>
            </div>

            <div className="field-row">
              <div className="field-group">
                <label htmlFor="post-target-date" className="field-label">
                  Target deadline <span className="req-star">*</span>
                </label>
                <input
                  id="post-target-date"
                  type="text"
                  className="text-input"
                  placeholder="2027-12-31 or Q4 2027"
                  value={targetDate}
                  onChange={(e) => setTargetDate(e.target.value)}
                  maxLength={32}
                  required
                />
              </div>
              <div className="field-group">
                <label htmlFor="post-status" className="field-label">
                  Current status
                </label>
                <select
                  id="post-status"
                  className="select-input"
                  value={status}
                  onChange={(e) => setStatus(e.target.value as PromiseStatus)}
                >
                  {STATUSES.map((st) => (
                    <option key={st} value={st}>
                      {STATUS_META[st].label}
                    </option>
                  ))}
                </select>
              </div>
            </div>

            <div className="field-group">
              <label htmlFor="post-source-url" className="field-label">
                Primary source URL <span className="req-star">*</span>
              </label>
              <div className="url-input-wrap">
                <Link2 size={15} className="url-input-icon" aria-hidden="true" />
                <input
                  id="post-source-url"
                  type="url"
                  className="text-input has-icon"
                  placeholder="https://official.gov/announcement-or-report"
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
              <label htmlFor="post-source-title" className="field-label">
                Source title <span className="req-star">*</span>
              </label>
              <input
                id="post-source-title"
                type="text"
                className="text-input"
                placeholder="e.g., Official City Budget Brief or Reuters"
                value={sourceTitle}
                onChange={(e) => setSourceTitle(e.target.value)}
                maxLength={140}
                required
              />
            </div>

            <div className="field-group">
              <label className="field-label">Card visual atmosphere</label>
              <div className="backdrop-picker">
                {BACKDROP_OPTIONS.map((opt) => (
                  <button
                    key={opt.key}
                    type="button"
                    className={`backdrop-thumb ${backdropKey === opt.key ? 'is-selected' : ''}`}
                    onClick={() => setBackdropKey(opt.key)}
                  >
                    <img src={opt.src} alt={opt.label} />
                    <span>{opt.label}</span>
                  </button>
                ))}
              </div>
            </div>

            {error && (
              <div className="form-alert" role="alert">
                {error}
              </div>
            )}

            <button
              type="submit"
              id="submit-promise-btn"
              className="submit-btn"
              disabled={submitting}
            >
              {submitting
                ? 'Publishing promise…'
                : isSignedIn
                  ? 'Publish to Kept feed'
                  : 'Sign in with Google & publish'}
            </button>
          </form>
        </div>
      </div>
    </div>
  );
}
