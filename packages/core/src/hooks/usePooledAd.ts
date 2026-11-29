/*
 * Copyright (c) 2016-present Invertase Limited & Contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this library except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *   http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 */

import { useCallback, useEffect, useRef, useState } from 'react';

import { AdEventType } from '../AdEventType';
import { getRegisteredAdPool } from '../internal/adPoolRegistry';
import type { AdError, AdErrorPayload } from '../types/AdError';
import { NativeError } from '../internal/NativeError';
import { AdFormat } from '../types/AdFormat';
import type { AdShowOptions } from '../types/AdShowOptions';
import type { PollResult, PooledAd } from '../types/AdPool';
import { useAdPool, type UseAdPoolStatus } from './useAdPool';

/**
 * Members present on every arm, so they are callable without narrowing.
 *
 * `poll` and `release` keep the same identity for the life of the hook
 * instance, so listing them in a dependency array does not re-run the effect
 * or callback that depends on them. `poolId` is sampled when `poll` runs (ref
 * updated each render): a new string on a later render does not change `poll`'s
 * identity.
 */
type UsePooledAdResultBase = {
  poolStatus: UseAdPoolStatus;
  available: boolean;
  observedCount: number;
  poll: () => Promise<PollResult>;
  release: () => PooledAd | null;
};

/**
 * Poll-on-demand hook state, discriminated on `status`.
 */
export type UsePooledAdResult = UsePooledAdResultBase &
  (
    | { status: 'idle'; ad: null; error: null }
    | { status: 'polling'; ad: PooledAd | null; error: null }
    | { status: 'filled'; ad: PooledAd; error: null }
    | { status: 'empty'; ad: null; error: null }
    | { status: 'timeout'; ad: null; error: null }
    | { status: 'no-fill'; ad: null; error: AdError }
    | { status: 'error'; ad: null; error: AdError }
    | { status: 'stale-by-policy'; ad: PooledAd | null; error: null }
    | { status: 'consumed'; ad: null; error: null }
  );

export type UsePooledAdStatus = UsePooledAdResult['status'];

type HookState = {
  status: UsePooledAdStatus;
  ad: PooledAd | null;
  error: AdError | null;
  available: boolean;
  observedCount: number;
};

const initialState: HookState = {
  status: 'idle',
  ad: null,
  error: null,
  available: false,
  observedCount: 0,
};

function emptyPollResult(): PollResult {
  return { status: 'empty' };
}

function pollErrorToAdError(payload: AdErrorPayload): AdError {
  if (payload instanceof NativeError) {
    return payload;
  }
  return Object.assign(
    NativeError.fromEvent(
      { code: payload.reason, message: payload.message },
      'googleMobileAds/pool',
    ),
    payload,
  );
}

function isDisplayPooledAd(ad: PooledAd): boolean {
  return ad.format === AdFormat.BANNER || ad.format === AdFormat.NATIVE;
}

type FullscreenPooledAd = Extract<
  PooledAd,
  {
    format:
      | AdFormat.INTERSTITIAL
      | AdFormat.REWARDED
      | AdFormat.REWARDED_INTERSTITIAL
      | AdFormat.APP_OPEN;
  }
>;

function isFullscreenPooledAd(ad: PooledAd): ad is FullscreenPooledAd {
  return (
    ad.format === AdFormat.INTERSTITIAL ||
    ad.format === AdFormat.REWARDED ||
    ad.format === AdFormat.REWARDED_INTERSTITIAL ||
    ad.format === AdFormat.APP_OPEN
  );
}

const hookWrappedShowKey = Symbol('rngmaHookWrappedShow');

type HookWrappedFullscreen = FullscreenPooledAd & {
  [hookWrappedShowKey]?: (options?: AdShowOptions) => Promise<void>;
};

function restoreHookWrappedShow(ad: PooledAd): void {
  if (!isFullscreenPooledAd(ad)) {
    return;
  }
  const wrapped = ad as HookWrappedFullscreen;
  const original = wrapped[hookWrappedShowKey];
  if (original) {
    wrapped.show = original;
    wrapped[hookWrappedShowKey] = undefined;
  }
}

/**
 * Poll-on-demand against a pool. Never polls during render.
 *
 * This hook is state-first: `poll()` updates `status`, `ad`, and `error`; do
 * not stash the returned ad in parallel state. It owns a filled ad until
 * `release()`:
 *
 * - a later poll supersedes and destroys the previous owned ad,
 * - unmount destroys owned inventory,
 * - concurrent polls coalesce per hook instance,
 * - calling `destroy()` while the hook owns the ad leaves dead inventory in
 *   hook state, so release first when ownership must move.
 *
 * `poolStatus` answers lookup/creation (`absent`, `creating`, `ready`,
 * `ready-degraded`, `error`); `status` answers polling (`polling`, `filled`,
 * `empty`, `timeout`, `no-fill`, `error`, `stale-by-policy`, `consumed`).
 * These vocabularies are intentionally separate. `consumed` fires when a
 * hook-owned pooled fullscreen ad that was shown emits `AdEventType.CLOSED`;
 * the hook then destroys it. That differs from the classic hook's `closed`,
 * which destroys nothing.
 *
 * `poll` and `release` keep stable callback identities while sampling the
 * latest `poolId`. Coalescing is per hook instance, not per pool: two
 * placements polling the same depth-1 pool can starve each other.
 *
 * A hook-owned fullscreen ad's `show()` keeps `PooledAd.show()`'s two error
 * channels: the promise rejects when a show was already requested or the
 * platform declines, and a destroyed ad (or invalid options with no show in
 * flight) throws synchronously. Unlike the fullscreen hooks' `show`, it is not
 * press-safe, so `.catch()` the promise and do not call it on a destroyed ad.
 *
 * @example Release when post-show events must outlive the hook
 * ```tsx
 * const { poll, release } = usePooledAd(poolConfig.poolId);
 *
 * const showNext = useCallback(async () => {
 *   const result = await poll();
 *   if (result.status !== 'filled' || result.ad.format !== AdFormat.INTERSTITIAL) return;
 *
 *   const ad = release();
 *   if (!ad || ad.format !== AdFormat.INTERSTITIAL || ad.isStaleByPolicy()) {
 *     ad?.destroy();
 *     return;
 *   }
 *   const off = ad.addAdEventListener(AdEventType.CLOSED, () => {
 *     off();
 *     ad.destroy();
 *   });
 *   // Just released and not destroyed, so show() can only reject here.
 *   await ad.show().catch(() => {
 *     off();
 *     ad.destroy();
 *   });
 * }, [poll, release]);
 * ```
 */
export function usePooledAd(poolId: string): UsePooledAdResult {
  const poolLookup = useAdPool(poolId);
  const poolIdRef = useRef(poolId);
  poolIdRef.current = poolId;

  const [state, setState] = useState<HookState>(initialState);
  const statePoolIdRef = useRef(poolId);
  const adRef = useRef<PooledAd | null>(null);
  const staleUnsubRef = useRef<(() => void) | null>(null);
  const inflightRef = useRef<Promise<PollResult> | null>(null);
  const ownedByHookRef = useRef(true);
  const mountedRef = useRef(true);

  useEffect(() => {
    mountedRef.current = true;
    return () => {
      mountedRef.current = false;
    };
  }, []);

  const clearStaleSub = () => {
    if (staleUnsubRef.current) {
      staleUnsubRef.current();
      staleUnsubRef.current = null;
    }
  };

  const destroyOwnedAd = () => {
    clearStaleSub();
    const ad = adRef.current;
    adRef.current = null;
    if (ad && ownedByHookRef.current) {
      try {
        ad.destroy();
      } catch {
        // ignore
      }
    }
  };

  const refreshAvailability = useCallback(async (id: string) => {
    const pool = getRegisteredAdPool(id);
    if (!pool) {
      setState(prev =>
        prev.available || prev.observedCount !== 0
          ? { ...prev, available: false, observedCount: 0 }
          : prev,
      );
      return;
    }
    try {
      const availability = await pool.getAvailability();
      // The id alone is not enough: a replacement pool can take the same id
      // while this read is in flight, so only the pool object that started the
      // read may publish it.
      if (!mountedRef.current || poolIdRef.current !== id || getRegisteredAdPool(id) !== pool) {
        return;
      }
      setState(prev =>
        prev.available === availability.available &&
        prev.observedCount === availability.observedCount
          ? prev
          : {
              ...prev,
              available: availability.available,
              observedCount: availability.observedCount,
            },
      );
    } catch {
      // leave prior availability
    }
  }, []);

  // `useAdPool` above already subscribes to the registry for this `poolId`, so
  // its lookup is the register / unregister signal: a second subscription here
  // only read availability again for every unrelated registry change.
  const lookupPool =
    poolLookup.status === 'ready' || poolLookup.status === 'ready-degraded'
      ? poolLookup.pool
      : null;

  useEffect(() => {
    // The registry stays the source of truth: a lookup published one render
    // behind the registry must not resurrect a pool this id no longer owns.
    const pool = lookupPool && getRegisteredAdPool(poolId) === lookupPool ? lookupPool : null;
    if (!pool) {
      setState(prev =>
        prev.available || prev.observedCount !== 0
          ? { ...prev, available: false, observedCount: 0 }
          : prev,
      );
      return;
    }
    void refreshAvailability(poolId);
    const unsub = pool.addListener(event => {
      if (
        event.type === 'available' ||
        event.type === 'exhausted' ||
        event.type === 'refreshed' ||
        event.type === 'expired'
      ) {
        void refreshAvailability(poolIdRef.current);
      }
    });
    return unsub;
  }, [poolId, lookupPool, refreshAvailability]);

  // Cleanup runs on `poolId` change and on unmount, so a new id never inherits
  // the previous pool's ad or status. `destroyOwnedAd` skips released ads
  // (`ownedByHookRef` is false after `release()`), so publisher-owned inventory
  // survives an id change.
  useEffect(() => {
    return () => {
      destroyOwnedAd();
      ownedByHookRef.current = true;
    };
  }, [poolId]);

  useEffect(() => {
    if (statePoolIdRef.current !== poolId) {
      statePoolIdRef.current = poolId;
      setState(initialState);
    }
  }, [poolId]);

  const watchStale = (ad: PooledAd) => {
    clearStaleSub();
    staleUnsubRef.current = ad.onStaleByPolicy(() => {
      if (!mountedRef.current || adRef.current !== ad || !ownedByHookRef.current) {
        return;
      }
      if (isDisplayPooledAd(ad)) {
        // Already-rendered display inventory stays put; fullscreen is destroyed.
        setState(prev => ({
          ...prev,
          status: 'stale-by-policy',
          ad,
          error: null,
        }));
        return;
      }
      try {
        ad.destroy();
      } catch {
        // ignore
      }
      adRef.current = null;
      clearStaleSub();
      setState(prev => ({
        ...prev,
        status: 'stale-by-policy',
        ad: null,
        error: null,
      }));
    });
  };

  const poll = useCallback((): Promise<PollResult> => {
    if (inflightRef.current) {
      return inflightRef.current;
    }
    if (!mountedRef.current) {
      return Promise.resolve(emptyPollResult());
    }
    const id = poolIdRef.current;
    const pool = getRegisteredAdPool(id);
    if (!pool) {
      const empty: PollResult = { status: 'empty' };
      const flight = Promise.resolve(empty).finally(() => {
        inflightRef.current = null;
      });
      inflightRef.current = flight;
      return flight;
    }

    setState(prev => ({
      ...prev,
      status: 'polling',
      error: null,
    }));

    const flight = pool
      .poll()
      .then(result => {
        if (!mountedRef.current || poolIdRef.current !== id) {
          if (result.status === 'filled') {
            try {
              result.ad.destroy();
            } catch {
              // ignore
            }
          }
          return emptyPollResult();
        }
        if (result.status === 'filled') {
          // Supersede prior owned ad.
          if (adRef.current && adRef.current !== result.ad && ownedByHookRef.current) {
            try {
              adRef.current.destroy();
            } catch {
              // ignore
            }
          }
          ownedByHookRef.current = true;
          adRef.current = result.ad;
          watchStale(result.ad);

          // Wrap show so hook-owned successful show → consumed (fullscreen only).
          //
          // SH-2: this wrapper must preserve `PooledAd.show()`'s two-channel
          // contract (see the long note in MobileAd.show()): a destroyed
          // instance / invalid options THROW synchronously, and the returned
          // promise REJECTS for not-loaded / already-requested / platform
          // decline. It must therefore NOT be `async` — an async function would
          // flatten the synchronous throw into a rejection and collapse both
          // channels into one. Pooled `show()` is the imperative surface (there
          // is no separate press-safe hook `show` callback for pools), so it is
          // intentionally not press-safe: callers `.catch()` the promise, and a
          // destroyed/misused ad throws synchronously like `MobileAd.show()`.
          if (isFullscreenPooledAd(result.ad)) {
            const fullscreen = result.ad as HookWrappedFullscreen;
            const originalShow = fullscreen.show.bind(fullscreen);
            fullscreen[hookWrappedShowKey] = originalShow;
            fullscreen.show = (options?: AdShowOptions): Promise<void> => {
              const consumeIfOwned = () => {
                if (adRef.current !== fullscreen || !ownedByHookRef.current) {
                  return;
                }
                try {
                  fullscreen.destroy();
                } catch {
                  // ignore
                }
                adRef.current = null;
                clearStaleSub();
                setState(prev => ({
                  ...prev,
                  status: 'consumed',
                  ad: null,
                  error: null,
                }));
                void refreshAvailability(poolIdRef.current);
              };
              // Sync channel: originalShow throws synchronously for destroyed /
              // invalid-options. Call it before wiring the close listener so
              // the throw propagates out of `show()` synchronously and no
              // listener is leaked.
              const showPromise = originalShow(options);
              const offClosed = fullscreen.addAdEventListener(AdEventType.CLOSED, () => {
                offClosed();
                consumeIfOwned();
              });
              // Promise channel: a rejection (decline / not-loaded / already
              // requested) removes the listener and propagates unchanged.
              return showPromise.catch((error: unknown) => {
                offClosed();
                throw error;
              });
            };
          }

          setState(prev => ({
            ...prev,
            status: 'filled',
            ad: result.ad,
            error: null,
          }));
        } else if (result.status === 'empty') {
          setState(prev => ({ ...prev, status: 'empty', ad: null, error: null }));
        } else if (result.status === 'timeout') {
          setState(prev => ({ ...prev, status: 'timeout', ad: null, error: null }));
        } else if (result.status === 'no-fill') {
          setState(prev => ({
            ...prev,
            status: 'no-fill',
            ad: null,
            error: pollErrorToAdError(result.error),
          }));
        } else {
          setState(prev => ({
            ...prev,
            status: 'error',
            ad: null,
            error: pollErrorToAdError(result.error),
          }));
        }
        void refreshAvailability(id);
        return result;
      })
      .finally(() => {
        inflightRef.current = null;
      });

    inflightRef.current = flight;
    return flight;
  }, [refreshAvailability]);

  const release = useCallback((): PooledAd | null => {
    const ad = adRef.current;
    if (!ad) {
      return null;
    }
    ownedByHookRef.current = false;
    restoreHookWrappedShow(ad);
    clearStaleSub();
    adRef.current = null;
    setState(prev => ({
      ...prev,
      status: 'idle',
      ad: null,
      error: null,
    }));
    return ad;
  }, []);

  return {
    status: state.status,
    ad: state.ad,
    error: state.error,
    poolStatus: poolLookup.status,
    available: state.available,
    observedCount: state.observedCount,
    poll,
    release,
  } as UsePooledAdResult;
}
