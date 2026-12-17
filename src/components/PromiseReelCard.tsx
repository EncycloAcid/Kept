import { useState } from 'react';
import {
  ArrowUpRight,
  BadgeCheck,
  Bookmark,
  BookmarkCheck,
  Calendar,
  FileCheck2,
  MapPin,
  Share2,
  Shuffle,
  Trash2,
} from 'lucide-react';
import type { CivicPromise, PromiseStatus, SourceVerification } from '../types';
import {
  CATEGORY_LABELS,
  formatShortDate,
  getBackdropSrc,
  ROLE_LABELS,
  STATUS_META,
} from '../utils';

interface PromiseReelCardProps {
  promise: CivicPromise;
  verifications: SourceVerification[];
  index: number;
  total: number;
  isEndorsed: boolean;
  isOwner: boolean;
  isEndorsing: boolean;
  onEndorse: (promiseId: string) => void;
  onOpenSources: (promise: CivicPromise, startInVerifyMode: boolean) => void;
  onShare: (promise: CivicPromise) => void;
  onShuffle: () => void;
  onDeletePromise: (promiseId: string) => Promise<void>;
}

export function PromiseReelCard({
  promise,
  verifications,
  index,
  total,
  isEndorsed,
  isOwner,
  isEndorsing,
  onEndorse,
  onOpenSources,
  onShare,
  onShuffle,
  onDeletePromise,
}: PromiseReelCardProps) {
  const [expanded, setExpanded] = useState(false);
  const [confirmDelete, setConfirmDelete] = useState(false);
  const [deleting, setDeleting] = useState(false);

  const latestVerification = verifications[0] ?? null;
  const effectiveStatus: PromiseStatus = latestVerification
    ? latestVerification.verdict
    : promise.status;
  const activeSourceUrl = latestVerification ? latestVerification.sourceUrl : promise.sourceUrl;
  const activeSourceDomain = latestVerification
    ? latestVerification.sourceDomain
    : promise.sourceDomain;
  const activeSourceTitle = latestVerification
    ? latestVerification.sourceTitle
    : promise.sourceTitle;

  const totalSources = verifications.length + 1;
  const statusInfo = STATUS_META[effectiveStatus];
  const needsExpand = promise.details.length > 155;

  async function handleConfirmDelete() {
    setDeleting(true);
    try {
      await onDeletePromise(promise.id);
    } finally {
      setDeleting(false);
      setConfirmDelete(false);
    }
  }

  return (
    <article
      className="reel-slide"
      data-promise-id={promise.id}
      aria-label={`${promise.officialName}: ${promise.title}`}
    >
      <img
        className="reel-backdrop"
        src={getBackdropSrc(promise.backdropKey)}
        alt=""
        aria-hidden="true"
        loading={index <= 1 ? 'eager' : 'lazy'}
      />
      <div className="reel-vignette" aria-hidden="true" />
      <div className="reel-grain" aria-hidden="true" />

      <div className="reel-content">
        <div className="reel-meta-top">
          <div className="reel-meta-tags">
            <span className="meta-chip meta-chip-role">{ROLE_LABELS[promise.officialRole]}</span>
            <span className="meta-chip">{CATEGORY_LABELS[promise.category]}</span>
          </div>
          <span className="reel-counter" aria-label={`Promise ${index + 1} of ${total}`}>
            {String(index + 1).padStart(2, '0')} / {String(total).padStart(2, '0')}
          </span>
        </div>

        <div className="reel-lower">
          <div className="reel-copy-column">
            <div className="status-row">
              <span className={`status-stamp status-stamp-${effectiveStatus}`}>
                {statusInfo.shortLabel}
              </span>
              <button
                type="button"
                className="source-count-link"
                onClick={() => onOpenSources(promise, false)}
              >
                <FileCheck2 size={13} aria-hidden="true" />
                <span>
                  {totalSources} {totalSources === 1 ? 'verified source' : 'verified sources'}
                </span>
              </button>
            </div>

            <div className="official-line">
              <span className="official-name">{promise.officialName}</span>
              <span className="official-dot" aria-hidden="true">
                ·
              </span>
              <span className="official-location">
                <MapPin size={12} aria-hidden="true" />
                {promise.location}
              </span>
            </div>

            <h2 className="promise-headline">{promise.title}</h2>

            <p className={`promise-details ${expanded ? 'is-expanded' : ''}`}>
              {promise.details}
            </p>
            {needsExpand && (
              <button
                type="button"
                className="text-toggle-btn"
                onClick={() => setExpanded((prev) => !prev)}
              >
                {expanded ? 'Show less' : 'Read full promise'}
              </button>
            )}

            <div className="promise-submeta">
              <span className="submeta-item">
                <Calendar size={12} aria-hidden="true" />
                Target {promise.targetDate}
              </span>
              <span className="submeta-sep" aria-hidden="true">
                ·
              </span>
              <span className="submeta-item">By {promise.authorName}</span>
              <span className="submeta-sep" aria-hidden="true">
                ·
              </span>
              <span className="submeta-item">
                {formatShortDate(latestVerification ? latestVerification.createdAt : promise.updatedAt)}
              </span>
            </div>

            <a
              className="primary-source-card"
              href={activeSourceUrl}
              target="_blank"
              rel="noopener noreferrer"
              title={`Open source at ${activeSourceDomain}`}
            >
              <div className="primary-source-copy">
                <span className="primary-source-eyebrow">
                  {latestVerification ? 'Latest confirming source' : 'Primary source'} ·{' '}
                  {activeSourceDomain}
                </span>
                <span className="primary-source-title">{activeSourceTitle}</span>
              </div>
              <ArrowUpRight size={17} className="primary-source-arrow" aria-hidden="true" />
            </a>

            <div className="card-cta-row">
              <button
                type="button"
                className="verify-cta-btn"
                onClick={() => onOpenSources(promise, true)}
              >
                <BadgeCheck size={16} aria-hidden="true" />
                <span>Add source to confirm status</span>
              </button>
              {isOwner && !confirmDelete && (
                <button
                  type="button"
                  className="owner-delete-btn"
                  onClick={() => setConfirmDelete(true)}
                  aria-label="Delete your promise"
                  title="Delete your promise"
                >
                  <Trash2 size={15} aria-hidden="true" />
                </button>
              )}
              {isOwner && confirmDelete && (
                <div className="inline-confirm">
                  <button
                    type="button"
                    className="inline-confirm-yes"
                    disabled={deleting}
                    onClick={handleConfirmDelete}
                  >
                    {deleting ? 'Deleting…' : 'Delete'}
                  </button>
                  <button
                    type="button"
                    className="inline-confirm-no"
                    disabled={deleting}
                    onClick={() => setConfirmDelete(false)}
                  >
                    Cancel
                  </button>
                </div>
              )}
            </div>
          </div>

          <aside className="reel-action-rail" aria-label="Promise actions">
            <button
              type="button"
              id={`endorse-btn-${promise.id}`}
              className={`rail-btn ${isEndorsed ? 'is-endorsed' : ''}`}
              disabled={isEndorsing}
              onClick={() => onEndorse(promise.id)}
              aria-pressed={isEndorsed}
              aria-label={isEndorsed ? 'Remove endorsement' : 'Endorse and save promise'}
            >
              <span className="rail-icon-wrap">
                {isEndorsed ? (
                  <BookmarkCheck size={22} aria-hidden="true" />
                ) : (
                  <Bookmark size={22} aria-hidden="true" />
                )}
              </span>
              <span className="rail-label">{promise.endorseCount}</span>
            </button>

            <button
              type="button"
              id={`sources-btn-${promise.id}`}
              className="rail-btn"
              onClick={() => onOpenSources(promise, false)}
              aria-label={`View ${totalSources} sources`}
            >
              <span className="rail-icon-wrap">
                <FileCheck2 size={21} aria-hidden="true" />
              </span>
              <span className="rail-label">{totalSources}</span>
            </button>

            <button
              type="button"
              id={`verify-btn-${promise.id}`}
              className="rail-btn rail-btn-verify"
              onClick={() => onOpenSources(promise, true)}
              aria-label="Confirm goal status with a source"
            >
              <span className="rail-icon-wrap">
                <BadgeCheck size={22} aria-hidden="true" />
              </span>
              <span className="rail-label">Verify</span>
            </button>

            <button
              type="button"
              id={`share-btn-${promise.id}`}
              className="rail-btn"
              onClick={() => onShare(promise)}
              aria-label="Copy link to promise"
            >
              <span className="rail-icon-wrap">
                <Share2 size={20} aria-hidden="true" />
              </span>
              <span className="rail-label">Share</span>
            </button>

            <button
              type="button"
              className="rail-btn"
              onClick={onShuffle}
              aria-label="Shuffle feed randomly"
              title="Shuffle feed"
            >
              <span className="rail-icon-wrap">
                <Shuffle size={19} aria-hidden="true" />
              </span>
              <span className="rail-label">Shuffle</span>
            </button>
          </aside>
        </div>
      </div>
    </article>
  );
}
