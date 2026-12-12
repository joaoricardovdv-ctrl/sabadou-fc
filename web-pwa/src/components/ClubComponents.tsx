import React from 'react';
import { Star } from 'lucide-react';

export const ClubCrestLogo: React.FC<{
  customCrestUrl?: string | null;
  size?: number;
}> = ({ customCrestUrl, size = 56 }) => {
  return (
    <div
      style={{
        width: size,
        height: size,
        borderRadius: '50%',
        overflow: 'hidden',
        border: '2px solid rgba(255,255,255,0.35)',
        background: '#132054',
        flexShrink: 0,
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        boxShadow: '0 4px 14px rgba(0,0,0,0.35)',
      }}
    >
      <img
        src={customCrestUrl || '/icons/sabadou-crest.png'}
        alt="Escudo Sabadou FC"
        style={{ width: '100%', height: '100%', objectFit: 'cover' }}
      />
    </div>
  );
};

export const PlayerAvatar: React.FC<{
  name: string;
  photoUrl?: string | null;
  size?: number;
}> = ({ name, photoUrl, size = 44 }) => {
  const initials = name
    .trim()
    .split(/\s+/)
    .slice(0, 2)
    .map((p) => p[0]?.toUpperCase() ?? '')
    .join('');

  return (
    <div
      style={{
        width: size,
        height: size,
        borderRadius: '50%',
        overflow: 'hidden',
        flexShrink: 0,
        background: 'var(--avatar-bg)',
        border: '2px solid var(--avatar-border)',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        color: '#FFFFFF',
        fontWeight: 800,
        fontSize: Math.max(12, Math.round(size * 0.36)),
      }}
    >
      {photoUrl ? (
        <img
          src={photoUrl}
          alt={name}
          style={{ width: '100%', height: '100%', objectFit: 'cover' }}
        />
      ) : (
        initials || '?'
      )}
    </div>
  );
};

export const StarRatingBadge: React.FC<{ stars: number; compact?: boolean }> = ({
  stars,
  compact = true,
}) => (
  <span
    className="badge badge-gold"
    style={{ padding: compact ? '2px 7px' : '4px 10px', fontSize: compact ? 11.5 : 13 }}
  >
    <Star size={compact ? 11 : 13} fill="currentColor" />
    {stars.toFixed(1)}
  </span>
);

export const SectionHeader: React.FC<{
  title: string;
  subtitle?: string;
  trailing?: React.ReactNode;
}> = ({ title, subtitle, trailing }) => (
  <div className="section-header">
    <div style={{ minWidth: 0 }}>
      <div className="section-title-row">
        <span className="section-bar" />
        <h2 className="section-title">{title}</h2>
      </div>
      {subtitle && <p className="section-subtitle">{subtitle}</p>}
    </div>
    {trailing && <div style={{ flexShrink: 0 }}>{trailing}</div>}
  </div>
);
