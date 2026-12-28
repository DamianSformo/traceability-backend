# Login rate limiting

Each backend process permits at most five failed logins per peer IP in a rolling
15-minute window. A sixth request receives HTTP 429; successes and unrelated
errors do not add failures or erase earlier failures. Concurrent logins reserve
slots, so requests can temporarily receive 429 while earlier attempts are
still running. State is in memory, resets on restart, and is not shared across
instances. At 10,000 tracked addresses, new addresses are rejected until an
idle entry expires; existing entries are not evicted early.

The limiter unwraps servlet request wrappers and uses the container's remote
address, not `Forwarded` or `X-Forwarded-For`. With an ordinary reverse proxy
this groups all its clients under the proxy IP. For per-client limits, configure
the servlet container's native remote-IP support to trust only known proxies,
have those proxies remove client-supplied forwarding headers and set sanitized
ones, and block direct access to the backend. Do not rely on Spring's framework
forwarded-header wrapper to identify clients: it is deliberately unwrapped.
Even without native remote-IP support, restrict backend access and sanitize
forwarded headers because the application uses them for other purposes.
