import { Client, type IMessage, type StompSubscription } from '@stomp/stompjs';
import { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState, type ReactNode } from 'react';
import { useAuth } from '../auth/AuthContext';

export type ConnectionState = 'disconnected' | 'connecting' | 'connected';

interface RealtimeState {
  state: ConnectionState;
  /** Subscribes to a STOMP destination; returns an unsubscribe function. */
  subscribe: <T>(destination: string, onMessage: (payload: T) => void) => () => void;
}

const RealtimeContext = createContext<RealtimeState | null>(null);

function websocketUrl(): string {
  const configured = import.meta.env.VITE_WS_URL;
  if (configured) return configured;
  const protocol = window.location.protocol === 'https:' ? 'wss' : 'ws';
  return `${protocol}://${window.location.host}/ws`;
}

/**
 * One STOMP connection per signed-in user, authenticated with the JWT in the CONNECT frame.
 * Reconnects automatically; subscriptions made while offline are applied on (re)connect.
 */
export function RealtimeProvider({ children }: { children: ReactNode }) {
  const { token } = useAuth();
  const [state, setState] = useState<ConnectionState>('disconnected');
  const clientRef = useRef<Client | null>(null);
  // destination -> listeners, so subscriptions survive reconnections
  const listenersRef = useRef(new Map<string, Set<(message: IMessage) => void>>());
  const stompSubsRef = useRef(new Map<string, StompSubscription>());

  const attach = useCallback((client: Client, destination: string) => {
    if (!client.connected || stompSubsRef.current.has(destination)) return;
    const subscription = client.subscribe(destination, (message) => {
      listenersRef.current.get(destination)?.forEach((listener) => listener(message));
    });
    stompSubsRef.current.set(destination, subscription);
  }, []);

  useEffect(() => {
    if (!token) return;
    const stompSubs = stompSubsRef.current;
    const client = new Client({
      brokerURL: websocketUrl(),
      connectHeaders: { Authorization: `Bearer ${token}` },
      reconnectDelay: 5_000,
      heartbeatIncoming: 10_000,
      heartbeatOutgoing: 10_000,
      beforeConnect: () => setState('connecting'),
      onConnect: () => {
        setState('connected');
        stompSubs.clear();
        listenersRef.current.forEach((_, destination) => attach(client, destination));
      },
      onWebSocketClose: () => setState('connecting'),
      onStompError: (frame) => console.warn('STOMP error', frame.headers.message),
    });
    clientRef.current = client;
    client.activate();
    return () => {
      clientRef.current = null;
      stompSubs.clear();
      void client.deactivate();
      setState('disconnected');
    };
  }, [token, attach]);

  const subscribe = useCallback(
    <T,>(destination: string, onMessage: (payload: T) => void) => {
      const listener = (message: IMessage) => onMessage(JSON.parse(message.body) as T);
      const listeners = listenersRef.current.get(destination) ?? new Set();
      listeners.add(listener);
      listenersRef.current.set(destination, listeners);
      if (clientRef.current) attach(clientRef.current, destination);

      return () => {
        listeners.delete(listener);
        if (listeners.size === 0) {
          listenersRef.current.delete(destination);
          stompSubsRef.current.get(destination)?.unsubscribe();
          stompSubsRef.current.delete(destination);
        }
      };
    },
    [attach],
  );

  const value = useMemo(() => ({ state, subscribe }), [state, subscribe]);
  return <RealtimeContext.Provider value={value}>{children}</RealtimeContext.Provider>;
}

export function useRealtime(): RealtimeState {
  const context = useContext(RealtimeContext);
  if (!context) throw new Error('useRealtime must be used inside <RealtimeProvider>');
  return context;
}

/** Subscribes for the lifetime of the calling component. */
export function useSubscription<T>(destination: string | null, onMessage: (payload: T) => void) {
  const { subscribe } = useRealtime();
  const handlerRef = useRef(onMessage);
  useEffect(() => {
    handlerRef.current = onMessage;
  });
  useEffect(() => {
    if (!destination) return;
    return subscribe<T>(destination, (payload) => handlerRef.current(payload));
  }, [destination, subscribe]);
}
