/*
 * Copyright (c) 2026, The casual project. All rights reserved.
 *
 * This software is licensed under the MIT license, https://opensource.org/licenses/MIT
 */

package se.laz.casual.test.tdk8s.launcher

import org.junit.platform.launcher.LauncherSession
import org.junit.platform.launcher.LauncherSessionListener
import se.laz.casual.test.tdk8s.controller.provisioning.RetainedServiceRegistry
import spock.lang.Specification

class TestKubeLauncherSessionListenerTest extends Specification
{
    TestKubeLauncherSessionListener listener = new TestKubeLauncherSessionListener()
    LauncherSession session = Mock()

    def cleanup()
    {
        RetainedServiceRegistry.beginSession()
    }

    def "ServiceLoader discovers TestKubeLauncherSessionListener."()
    {
        when:
        List<LauncherSessionListener> listeners = ServiceLoader.load( LauncherSessionListener ).stream()
                .map { it.get() }
                .toList()

        then:
        listeners.any { it instanceof TestKubeLauncherSessionListener }
    }

    def "launcherSessionOpened activates session and launcherSessionClosed deactivates and cleans up."()
    {
        when:
        listener.launcherSessionOpened( session )

        then:
        RetainedServiceRegistry.isSessionActive()

        when:
        listener.launcherSessionClosed( session )

        then:
        !RetainedServiceRegistry.isSessionActive()
    }
}
