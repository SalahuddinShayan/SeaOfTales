export function EarlyAccessLock() {
  return (
    <span className="early-access-lock" role="img" aria-label="Early Access">
      <svg viewBox="0 0 16 16" aria-hidden="true">
        <rect x="3" y="7" width="10" height="8" rx="1.5" />
        <path d="M5.5 7V5a2.5 2.5 0 0 1 5 0v2" />
      </svg>
    </span>
  );
}

export function SeashellAmount({ amount }: Readonly<{ amount: number }>) {
  return (
    <span className="seashell-amount" aria-label={`${amount} Seashells`}>
      <span aria-hidden="true">🐚</span>
      <span>{amount}</span>
    </span>
  );
}
