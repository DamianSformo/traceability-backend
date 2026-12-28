package com.tatu.traceability.auth;

import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.function.LongSupplier;

@Component
public class LoginRateLimiter {
    private static final int MAX_FAILURES = 5;
    private static final int MAX_ADDRESSES = 10_000;
    private static final long WINDOW_NANOS = Duration.ofMinutes(15).toNanos();

    private final Map<String, State> addresses = new HashMap<>();
    private final LongSupplier ticker;
    private final int maxAddresses;

    public LoginRateLimiter() {
        this(System::nanoTime, MAX_ADDRESSES);
    }

    LoginRateLimiter(LongSupplier ticker, int maxAddresses) {
        this.ticker = ticker;
        this.maxAddresses = maxAddresses;
    }

    synchronized Attempt begin(String address) {
        long now = ticker.getAsLong();
        State state = addresses.get(address);
        if (state == null) {
            if (addresses.size() >= maxAddresses) {
                addresses.entrySet().removeIf(entry -> {
                    expire(entry.getValue(), now);
                    return entry.getValue().inFlight == 0 && entry.getValue().failures.isEmpty();
                });
            }
            if (addresses.size() >= maxAddresses) {
                throw new LoginRateLimitException();
            }
            state = new State();
            addresses.put(address, state);
        }
        expire(state, now);
        if (state.failures.size() + state.inFlight >= MAX_FAILURES) {
            throw new LoginRateLimitException();
        }
        state.inFlight++;
        return new Attempt(address, state);
    }

    private void expire(State state, long now) {
        while (!state.failures.isEmpty() && now - state.failures.peekFirst() >= WINDOW_NANOS) {
            state.failures.removeFirst();
        }
    }

    private static class State {
        private final ArrayDeque<Long> failures = new ArrayDeque<>();
        private int inFlight;
    }

    final class Attempt implements AutoCloseable {
        private final String address;
        private final State state;
        private boolean failed;
        private boolean closed;

        private Attempt(String address, State state) {
            this.address = address;
            this.state = state;
        }

        void failed() {
            failed = true;
        }

        @Override
        public void close() {
            synchronized (LoginRateLimiter.this) {
                if (closed) {
                    return;
                }
                closed = true;
                long now = ticker.getAsLong();
                expire(state, now);
                state.inFlight--;
                if (failed) {
                    state.failures.addLast(now);
                }
                if (state.inFlight == 0 && state.failures.isEmpty()) {
                    addresses.remove(address);
                }
            }
        }
    }
}
