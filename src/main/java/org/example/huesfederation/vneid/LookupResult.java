package org.example.huesfederation.vneid;

import org.keycloak.models.UserModel;

/**
 * Typed result of a local-user lookup, distinguishing three mutually
 * exclusive outcomes so callers never need to interpret {@code null}.
 */
public sealed interface LookupResult permits LookupResult.Found,
        LookupResult.NotFound,
        LookupResult.Duplicate {

    /** A unique local account was resolved successfully. */
    record Found(UserModel user) implements LookupResult {}

    /** No local account matched the supplied CCCD. */
    record NotFound() implements LookupResult {}

    /**
     * More than one local account shares the same CCCD — indicates a data
     * integrity violation that must be investigated before login can proceed.
     */
    record Duplicate() implements LookupResult {}

    // -----------------------------------------------------------------------
    // Convenience factories
    // -----------------------------------------------------------------------

    static LookupResult found(UserModel user)  { return new Found(user);    }
    static LookupResult notFound()             { return new NotFound();     }
    static LookupResult duplicate()            { return new Duplicate();    }
}