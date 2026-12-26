import React from 'react';
import { X } from 'lucide-react';

/**
 * Original vector emblem representing Miniten Launcher's emerald mossy cube.
 * No proprietary Minecraft logos or artwork.
 */
export function MinitenCubeMark({ className = 'w-9 h-9' }: { className?: string }) {
  return (
    <svg
      viewBox="0 0 64 64"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      className={className}
      aria-hidden="true"
    >
      <path d="M32 6L56 19L32 32L8 19L32 6Z" fill="#4ADE80" />
      <path d="M8 19L32 32V58L8 45V19Z" fill="#166534" />
      <path d="M32 32L56 19V45L32 58V32Z" fill="#0F2619" />
      <path d="M32 25L41 35L32 45L23 35L32 25Z" fill="#34D399" />
      <path d="M32 29L36.5 35L32 41L27.5 35L32 29Z" fill="#D1FAE5" />
    </svg>
  );
}

/**
 * 4-block pixel loading animation styled for mid-range Android smoothness.
 */
export function PixelBlockLoader({ label }: { label?: string }) {
  return (
    <div className="flex items-center gap-3" role="status" aria-label={label || 'Loading'}>
      <div className="flex items-center gap-1">
        <span className="w-2 h-2 bg-emerald-400 pixel-block-1" />
        <span className="w-2 h-2 bg-emerald-400 pixel-block-2" />
        <span className="w-2 h-2 bg-emerald-400 pixel-block-3" />
        <span className="w-2 h-2 bg-emerald-400 pixel-block-4" />
      </div>
      {label && <span className="text-xs text-[var(--text-muted)]">{label}</span>}
    </div>
  );
}

/**
 * Resilient media image wrapper with CSS gradient fallback (Zero-Broken-Image policy).
 */
export function VoxelMediaImage({
  src,
  alt,
  className = '',
}: {
  src: string;
  alt: string;
  className?: string;
}) {
  const [failed, setFailed] = React.useState(false);

  if (failed) {
    return (
      <div
        className={`flex items-center justify-center bg-gradient-to-br from-[#0b1f14] via-[#122d1d] to-[#07110b] ${className}`}
        role="img"
        aria-label={alt}
      >
        <MinitenCubeMark className="w-12 h-12 opacity-60" />
      </div>
    );
  }

  return (
    <img
      src={src}
      alt={alt}
      referrerPolicy="no-referrer"
      onError={() => setFailed(true)}
      className={className}
    />
  );
}

/**
 * Phase notice dialog used for the Play action and planned backend interactions.
 */
export function NoticeModal({
  title,
  message,
  meta,
  onClose,
}: {
  title: string;
  message: string;
  meta?: string;
  onClose: () => void;
}) {
  React.useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose();
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [onClose]);

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 p-4 backdrop-blur-sm"
      role="dialog"
      aria-modal="true"
      aria-labelledby="notice-modal-title"
      onClick={onClose}
    >
      <div
        className="w-full max-w-md rounded-xl border border-[var(--forest-border)] bg-[var(--forest-elevated)] p-6 shadow-2xl screen-reveal"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="flex items-start justify-between gap-4">
          <div className="flex items-center gap-3">
            <MinitenCubeMark className="w-8 h-8 shrink-0" />
            <h2 id="notice-modal-title" className="font-display text-lg font-bold text-[var(--text-primary)]">
              {title}
            </h2>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close dialog"
            className="flex h-9 w-9 items-center justify-center rounded-lg text-[var(--text-muted)] transition-colors hover:bg-white/5 hover:text-[var(--text-primary)]"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        <p className="mt-4 whitespace-pre-line text-sm leading-relaxed text-[var(--text-secondary)]">
          {message}
        </p>

        {meta && (
          <p className="mt-3 rounded-lg border border-[var(--forest-border)] bg-[var(--forest-obsidian)]/60 px-3 py-2 font-mono-tabular text-xs text-emerald-300">
            {meta}
          </p>
        )}

        <div className="mt-6 flex justify-end">
          <button
            type="button"
            onClick={onClose}
            className="min-h-[44px] rounded-lg bg-[var(--emerald-core)] px-5 py-2 text-sm font-semibold text-[#041109] transition-colors hover:bg-[var(--emerald-bright)] whitespace-nowrap"
          >
            Understood
          </button>
        </div>
      </div>
    </div>
  );
}
