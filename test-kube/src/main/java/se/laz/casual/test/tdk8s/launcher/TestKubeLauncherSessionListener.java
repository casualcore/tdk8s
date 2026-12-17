/*
 * Copyright (c) 2026, The casual project. All rights reserved.
 *
 * This software is licensed under the MIT license, https://opensource.org/licenses/MIT
 */

package se.laz.casual.test.tdk8s.launcher;

import org.junit.platform.launcher.LauncherSession;
import org.junit.platform.launcher.LauncherSessionListener;
import se.laz.casual.test.tdk8s.controller.provisioning.RetainedServiceRegistry;

/**
 * JUnit Platform {@link LauncherSessionListener} that enables Service retention across
 * {@code TestKube} instances for the duration of a test session and deletes all retained
 * Services when the session closes.
 */
public class TestKubeLauncherSessionListener implements LauncherSessionListener
{
    @Override
    public void launcherSessionOpened( LauncherSession session )
    {
        RetainedServiceRegistry.beginSession();
    }

    @Override
    public void launcherSessionClosed( LauncherSession session )
    {
        RetainedServiceRegistry.endSessionAndCleanup();
    }
}
