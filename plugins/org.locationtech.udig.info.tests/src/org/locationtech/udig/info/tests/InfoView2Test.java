/*
 *    uDig - User Friendly Desktop Internet GIS client
 *    http://udig.refractions.net
 *    (C) 2026, Refractions Research Inc.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v1.0
 * (http://www.eclipse.org/legal/epl-v10.html), and the Refractions BSD
 * License v1.0 (http://udig.refractions.net/files/bsd3-v10.html).
 */
package org.locationtech.udig.info.tests;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.core.runtime.ILogListener;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Platform;
import org.eclipse.ui.IViewPart;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.junit.After;
import org.junit.Before;
import org.junit.Ignore;
import org.junit.Test;
import org.locationtech.udig.tool.info.internal.InfoView2;

/**
 * Opens the Information view (Window &gt; Show View &gt; Project &gt; Information) like a user does.
 * <p>
 * The view shows feature details in an SWT browser. If the browser cannot be created (on Linux
 * SWT needs a WebKitGTK version it supports), the workbench replaces the view by an error part
 * "Failed to create the part's controls".
 */
public class InfoView2Test {

    private final List<IStatus> loggedErrors = new ArrayList<>();

    private final ILogListener logListener = (status, plugin) -> {
        if (status.matches(IStatus.ERROR)) {
            loggedErrors.add(status);
        }
    };

    private IWorkbenchPage page;

    private IViewPart view;

    @Before
    public void setUp() {
        IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
        if (window == null) {
            window = PlatformUI.getWorkbench().getWorkbenchWindows()[0];
        }
        page = window.getActivePage();
        assertNotNull("No workbench page", page); //$NON-NLS-1$
        Platform.addLogListener(logListener);
    }

    @After
    public void tearDown() {
        Platform.removeLogListener(logListener);
        if (view != null) {
            page.hideView(view);
        }
    }

    @Ignore("SWT 4.23 cannot create the browser where only WebKitGTK 4.1 is installed (current Linux " //$NON-NLS-1$
            + "distributions): enable again with a newer Eclipse target platform") //$NON-NLS-1$
    @Test
    public void testInformationViewCreatesItsControls() throws Exception {
        view = page.showView(InfoView2.VIEW_ID);

        assertNotNull("Information view not opened", view); //$NON-NLS-1$
        assertTrue("Information view failed to create its controls, the workbench shows " //$NON-NLS-1$
                + view.getClass().getName() + " instead. Logged errors:" + describe(loggedErrors), //$NON-NLS-1$
                view instanceof InfoView2);
    }

    private static String describe(List<IStatus> statuses) {
        if (statuses.isEmpty()) {
            return " none"; //$NON-NLS-1$
        }
        StringBuilder text = new StringBuilder();
        for (IStatus status : statuses) {
            text.append("\n  ").append(status.getPlugin()).append(": ").append(status.getMessage()); //$NON-NLS-1$ //$NON-NLS-2$
            Throwable cause = status.getException();
            while (cause != null) {
                text.append("\n    caused by ").append(cause); //$NON-NLS-1$
                cause = cause.getCause();
            }
        }
        return text.toString();
    }
}
