interface IconProps {
  size?: number;
}

function baseProps(size: number) {
  return {
    width: size,
    height: size,
    viewBox: "0 0 24 24",
    fill: "none",
    stroke: "currentColor",
    strokeWidth: 1.6,
    strokeLinecap: "round" as const,
    strokeLinejoin: "round" as const,
    "aria-hidden": true,
  };
}

export function MailIcon({ size = 22 }: IconProps) {
  return (
    <svg {...baseProps(size)}>
      <rect x="3" y="5" width="18" height="14" rx="2.5" />
      <path d="m4.5 7.5 7.5 5.5 7.5-5.5" />
    </svg>
  );
}

export function FlakeIcon({ size = 22 }: IconProps) {
  return (
    <svg {...baseProps(size)}>
      <path d="M12 2.5v19M3.8 7.2l16.4 9.6M20.2 7.2 3.8 16.8" />
      <path d="M9.6 4.4 12 6.9l2.4-2.5M9.6 19.6 12 17.1l2.4 2.5" />
    </svg>
  );
}

export function LockIcon({ size = 22 }: IconProps) {
  return (
    <svg {...baseProps(size)}>
      <rect x="4.5" y="10" width="15" height="10" rx="2.5" />
      <path d="M8.2 10V7.6a3.8 3.8 0 0 1 7.6 0V10" />
      <path d="M12 14.2v1.8" />
    </svg>
  );
}

export function GiftIcon({ size = 20 }: IconProps) {
  return (
    <svg {...baseProps(size)}>
      <rect x="3" y="9" width="18" height="11" rx="2" />
      <path d="M3 13h18M12 9v11" />
      <path d="M12 9C9.5 9 7.5 7.8 7.5 6.2A2.2 2.2 0 0 1 12 5.4a2.2 2.2 0 0 1 4.5.8C16.5 7.8 14.5 9 12 9Z" />
    </svg>
  );
}
