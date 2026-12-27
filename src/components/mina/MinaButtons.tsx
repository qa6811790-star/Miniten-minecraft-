import React from 'react';

interface ContactButtonProps {
  onClick?: () => void;
  onHoverChange?: (hovering: boolean) => void;
  className?: string;
}

export function ContactButton({
  onClick,
  onHoverChange,
  className = '',
}: ContactButtonProps) {
  return (
    <button
      type="button"
      onClick={onClick}
      onMouseEnter={() => onHoverChange?.(true)}
      onMouseLeave={() => onHoverChange?.(false)}
      className={`mina-contact-btn rounded-full px-8 py-3 sm:px-10 sm:py-3.5 md:px-12 md:py-4 text-xs sm:text-sm md:text-base font-medium uppercase tracking-widest text-white whitespace-nowrap shrink-0 cursor-pointer ${className}`}
    >
      Contact Me
    </button>
  );
}

interface LiveProjectButtonProps {
  onClick?: () => void;
  className?: string;
}

export function LiveProjectButton({
  onClick,
  className = '',
}: LiveProjectButtonProps) {
  return (
    <button
      type="button"
      onClick={onClick}
      className={`rounded-full border-2 border-[#D7E2EA] px-8 py-3 sm:px-10 sm:py-3.5 text-sm sm:text-base font-medium uppercase tracking-widest text-[#D7E2EA] transition-colors duration-200 hover:bg-[#D7E2EA]/10 whitespace-nowrap shrink-0 cursor-pointer ${className}`}
    >
      Live Project
    </button>
  );
}
