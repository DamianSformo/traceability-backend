package com.tatu.traceability.auth;

public interface LoginRateLimiter {
    Attempt begin(String address);

    interface Attempt extends AutoCloseable {
        void failed();

        @Override
        void close();
    }
}
