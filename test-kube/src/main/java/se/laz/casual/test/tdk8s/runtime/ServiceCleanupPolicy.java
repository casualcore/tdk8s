/*
 * Copyright (c) 2026, The casual project. All rights reserved.
 *
 * This software is licensed under the MIT license, https://opensource.org/licenses/MIT
 */

package se.laz.casual.test.tdk8s.runtime;

import se.laz.casual.test.tdk8s.TestKube;

/**
 * Controls when Kubernetes {@link io.fabric8.kubernetes.api.model.Service} resources
 * managed by {@link TestKube} are deleted.
 */
public enum ServiceCleanupPolicy
{
    /**
     * Retain Services across {@link TestKube} instances for the duration of a JUnit Platform
     * test session and delete them once when the session closes.
     * <p>
     * Avoiding repeated Service deletion and recreation prevents ClusterIP churn,
     * {@code kube-proxy} synchronisation races, and stale DNS cache entries across tests.
     * When running outside a JUnit Platform session, Services are deleted immediately on
     * {@link TestKube#destroy()}.
     * </p>
     */
    DELAYED,

    /**
     * Delete Services immediately when {@link TestKube#destroy()} is called.
     * <p>
     * Avoid mixing {@code IMMEDIATE} and {@link #DELAYED} for the same Service name within a
     * single test session, as deleting and recreating a Service allocates a new ClusterIP and
     * may cause stale DNS entries; a warning is logged if mixed policies are detected.
     * </p>
     */
    IMMEDIATE
}
