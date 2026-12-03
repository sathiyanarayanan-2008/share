import React, { useEffect, useState } from 'react';
import { RefreshCw } from 'lucide-react';
import { subscribeServerStatus, ServerWakeStatus } from '../api/client';

export const ServerWakeBanner: React.FC = () => {
  const [status, setStatus] = useState<ServerWakeStatus>({ waking: false, retryAttempt: 0 });

  useEffect(() => {
    return subscribeServerStatus(setStatus);
  }, []);

  if (!status.waking) return null;

  return (
    <div
      role="status"
      aria-live="polite"
      className="bg-amber-950/90 border-b border-amber-500/40 text-amber-200 px-4 py-2 text-xs flex items-center justify-center gap-2.5 backdrop-blur-md"
    >
      <RefreshCw className="w-3.5 h-3.5 text-amber-400 animate-spin flex-shrink-0" />
      <span>
        Waking up cloud API server (free-tier cold start takes ~30–50s on first visit)...
        {status.retryAttempt > 0
          ? ` Auto-retrying connection (attempt ${status.retryAttempt}/4).`
          : ' Your data will load automatically.'}
      </span>
    </div>
  );
};
