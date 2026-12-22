package dev.casebase.commons.security;

/** Filled during a request. Empty in consumers and scheduled jobs, where nobody is calling. */
public final class CallerContext {

    private static final ThreadLocal<Caller> CURRENT = new ThreadLocal<>();

    private CallerContext() {
    }

    public static Caller current() {
        return CURRENT.get();
    }

    public static String name() {
        Caller caller = CURRENT.get();
        return caller == null ? null : caller.name();
    }

    static void set(Caller caller) {
        CURRENT.set(caller);
    }

    static void clear() {
        CURRENT.remove();
    }
}
