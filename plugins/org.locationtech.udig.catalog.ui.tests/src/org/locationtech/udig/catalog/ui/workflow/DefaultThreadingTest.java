/* uDig - User Friendly Desktop Internet GIS client
 * http://udig.refractions.net
 * (C) 2026, Open Source Geospatial Foundation (OSGeo)
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v1.0
 * (http://www.eclipse.org/legal/epl-v10.html), and the Refractions BSD
 * License v1.0 (http://udig.refractions.net/files/bsd3-v10.html).
 */
package org.locationtech.udig.catalog.ui.workflow;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;

import java.lang.ref.WeakReference;

import org.junit.Test;

public class DefaultThreadingTest {

    private static final long TIMEOUT_MILLIS = 20000;

    @Test(timeout = 60000)
    public void shutdownStopsThread() throws Exception {
        DefaultThreading threading = new DefaultThreading();
        threading.init();
        Thread workflowThread = workflowThread(threading);

        threading.shutdown();

        workflowThread.join(TIMEOUT_MILLIS);
        assertFalse(workflowThread.isAlive());
    }

    @Test(timeout = 60000)
    public void threadStopsWhenStrategyIsNoLongerUsed() throws Exception {
        Object[] threadAndStrategy = startUnusedStrategy();
        Thread workflowThread = (Thread) threadAndStrategy[0];
        @SuppressWarnings("unchecked")
        WeakReference<DefaultThreading> strategy = (WeakReference<DefaultThreading>) threadAndStrategy[1];

        collectGarbage(strategy);

        workflowThread.join(TIMEOUT_MILLIS);
        assertFalse(workflowThread.isAlive());
    }

    /**
     * Starts a strategy and keeps only a weak reference to it, so that it can be garbage collected.
     *
     * @return the workflow thread and the weak reference to the strategy
     */
    private static Object[] startUnusedStrategy() {
        DefaultThreading threading = new DefaultThreading();
        threading.init();
        Thread workflowThread = workflowThread(threading);
        return new Object[] { workflowThread, new WeakReference<>(threading) };
    }

    private static Thread workflowThread(DefaultThreading threading) {
        Thread[] thread = new Thread[1];
        threading.run(() -> thread[0] = Thread.currentThread());
        assertNotSame(Thread.currentThread(), thread[0]);
        return thread[0];
    }

    private static void collectGarbage(WeakReference<?> reference) throws InterruptedException {
        long end = System.currentTimeMillis() + TIMEOUT_MILLIS;
        while (reference.get() != null && System.currentTimeMillis() < end) {
            System.gc();
            Thread.sleep(50);
        }
        assertNull("still referenced", reference.get()); //$NON-NLS-1$
    }
}
