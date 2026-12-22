/**
 * uDig - User Friendly Desktop Internet GIS client
 * http://udig.refractions.net
 * (C) 2026, Open Source Geospatial Foundation (OSGeo)
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v1.0
 * (http://www.eclipse.org/legal/epl-v10.html), and the Refractions BSD
 * License v1.0 (http://udig.refractions.net/files/bsd3-v10.html).
 */
package org.locationtech.udig.catalog.tests.ui.workflow;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.HashMap;
import java.util.Map;

import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Shell;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.locationtech.udig.catalog.ui.workflow.State;
import org.locationtech.udig.catalog.ui.workflow.Workflow;
import org.locationtech.udig.catalog.ui.workflow.WorkflowWizard;
import org.locationtech.udig.catalog.ui.workflow.WorkflowWizardDialog;
import org.locationtech.udig.catalog.ui.workflow.WorkflowWizardPageProvider;

/**
 * Tests the state of the buttons of {@link WorkflowWizardDialog} while the user moves through the
 * pages.
 */
public class WorkflowWizardDialogButtonsTest {

    private SimpleState first;

    private SimpleState second;

    private Workflow workflow;

    private Shell shell;

    private TestDialog dialog;

    @Before
    public void setUp() {
        // the pages are registered by the class of the state
        first = new SimpleState() {
        };
        second = new SimpleState() {
        };
        Map<Class<? extends State>, WorkflowWizardPageProvider> pages = new HashMap<>();
        pages.put(first.getClass(), new SimplePage("one")); //$NON-NLS-1$
        pages.put(second.getClass(), new SimplePage("two")); //$NON-NLS-1$

        workflow = new Workflow(new State[] { first, second });
        shell = new Shell(Display.getDefault());
        dialog = new TestDialog(shell, new WorkflowWizard(workflow, pages));
        dialog.setBlockOnOpen(false);
        dialog.open();
    }

    @After
    public void tearDown() {
        dialog.close();
        shell.dispose();
    }

    @Test
    public void backIsDisabledAfterReturningToTheFirstPage() {
        assertFalse(isEnabled(IDialogConstants.BACK_ID));

        press(IDialogConstants.NEXT_ID);
        assertSame(second, workflow.getCurrentState());
        assertTrue(isEnabled(IDialogConstants.BACK_ID));

        press(IDialogConstants.BACK_ID);
        assertSame(first, workflow.getCurrentState());
        assertEquals("one", dialog.getCurrentPage().getName()); //$NON-NLS-1$
        assertFalse(isEnabled(IDialogConstants.BACK_ID));
        assertTrue(isEnabled(IDialogConstants.NEXT_ID));
    }

    @Test
    public void backIsDisabledWhenTheFirstPageCannotBeLeft() {
        first.run = false;

        press(IDialogConstants.NEXT_ID);

        assertSame(first, workflow.getCurrentState());
        assertFalse(isEnabled(IDialogConstants.BACK_ID));
        assertTrue(isEnabled(IDialogConstants.NEXT_ID));
    }

    @Test
    public void backOnTheFirstPageDoesNothing() {
        // not with the button: SWT would only log an exception of the listener
        dialog.backPressed();

        assertSame(first, workflow.getCurrentState());
        assertEquals("one", dialog.getCurrentPage().getName()); //$NON-NLS-1$
    }

    private boolean isEnabled(int buttonId) {
        return DialogDriver.findButton(dialog, buttonId).isEnabled();
    }

    private void press(int buttonId) {
        Button button = DialogDriver.findButton(dialog, buttonId);
        button.notifyListeners(SWT.Selection, new Event());
    }

    private static class TestDialog extends WorkflowWizardDialog {

        TestDialog(Shell parentShell, WorkflowWizard wizard) {
            super(parentShell, wizard);
        }

        @Override
        protected void backPressed() {
            super.backPressed();
        }
    }
}
