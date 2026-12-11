/*
 * Copyright (c) 2026, The casual project. All rights reserved.
 *
 * This software is licensed under the MIT license, https://opensource.org/licenses/MIT
 */

package se.laz.casual.test.tdk8s.watchers;

import io.fabric8.kubernetes.api.model.StatusDetails;

import java.util.Arrays;
import java.util.List;

/**
 * Check the status of watchers.
 */
public final class WatcherStatusChecker
{
    private WatcherStatusChecker()
    {
    }

    /**
     * If the operation status is empty, watchers provided are cancelled and there is no
     * need to continue watching them.
     *
     * @param statusDetails operation status.
     * @param watchers      that are monitoring the operation.
     * @return if the watchers should continue to be watched.
     */
    public static boolean continueWatching( List<StatusDetails> statusDetails, DeleteResourceWatcher<?>... watchers )
    {
        if( statusDetails != null && !statusDetails.isEmpty() )
        {
            return true;
        }

        Arrays.stream( watchers ).forEach( DeleteResourceWatcher::cancel );
        return false;
    }
}
