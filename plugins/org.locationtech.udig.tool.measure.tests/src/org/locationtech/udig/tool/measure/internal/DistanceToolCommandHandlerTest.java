/* uDig - User Friendly Desktop Internet GIS client
 * http://udig.refractions.net
 * (C) 2026, Refractions Research Inc.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v1.0
 * (http://www.eclipse.org/legal/epl-v10.html), and the Refractions BSD
 * License v1.0 (http://udig.refractions.net/files/bsd3-v10.html).
 */
package org.locationtech.udig.tool.measure.internal;

import static org.junit.Assert.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.eclipse.core.commands.ExecutionException;
import org.junit.Before;
import org.junit.Test;
import org.locationtech.udig.project.ui.tool.IToolContext;
import org.locationtech.udig.tool.measure.DistanceTool;

public class DistanceToolCommandHandlerTest {

    private static final String CLEAR_ACTION = "org.locationtech.udig.tool.edit.clearAction"; //$NON-NLS-1$

    private DistanceTool tool;

    private DistanceToolCommandHandler handler;

    @Before
    public void setUp() {
        tool = mock(DistanceTool.class);
        handler = new DistanceToolCommandHandler();
        handler.setTool(tool);
        handler.setCurrentCommandId(CLEAR_ACTION);
    }

    @Test
    public void clearWithInactiveToolDoesNothing() throws ExecutionException {
        when(tool.isActive()).thenReturn(false);
        when(tool.getContext()).thenReturn(null);

        assertNull(handler.execute(null));
        verify(tool, never()).reset();
    }

    @Test
    public void clearWithActiveToolWithoutContextDoesNothing() throws ExecutionException {
        when(tool.isActive()).thenReturn(true);
        when(tool.getContext()).thenReturn(null);

        assertNull(handler.execute(null));
        verify(tool, never()).reset();
    }

    @Test
    public void clearWithActiveToolResetsMeasurement() throws ExecutionException {
        IToolContext context = mock(IToolContext.class);
        when(tool.isActive()).thenReturn(true);
        when(tool.getContext()).thenReturn(context);
        when(context.getActionBars()).thenReturn(null);

        assertNull(handler.execute(null));
        verify(tool).reset();
    }

    @Test
    public void otherCommandDoesNothing() throws ExecutionException {
        handler.setCurrentCommandId("org.locationtech.udig.tool.edit.acceptAction"); //$NON-NLS-1$
        when(tool.isActive()).thenReturn(true);
        when(tool.getContext()).thenReturn(mock(IToolContext.class));

        assertNull(handler.execute(null));
        verify(tool, never()).reset();
    }

    @Test
    public void clearWithoutToolDoesNothing() throws ExecutionException {
        DistanceToolCommandHandler handlerWithoutTool = new DistanceToolCommandHandler();
        handlerWithoutTool.setCurrentCommandId(CLEAR_ACTION);

        assertNull(handlerWithoutTool.execute(null));
    }
}
